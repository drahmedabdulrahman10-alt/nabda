package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Short-lived foreground service that plays the salawat reminder on [AudioAttributes.USAGE_ALARM]
 * so it can be heard even while the phone's ringer is on silent or vibrate.
 */
class SalawatPlayerService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isForeground = false
    private var currentNotificationId = NabdaNotificationEngine.REQUEST_SALAWAT
    private var playbackGeneration = 0L

    private val safetyTimeoutRunnable = Runnable {
        stopPlayback(removeNotification = false)
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AudioManager::class.java)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent.action == ACTION_STOP) {
            val cancelId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, currentNotificationId)
            stopPlayback(removeNotification = true, cancelNotificationId = cancelId)
            return START_NOT_STICKY
        }

        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NabdaNotificationEngine.REQUEST_SALAWAT)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: DEFAULT_TITLE
        val body = intent.getStringExtra(EXTRA_BODY) ?: DEFAULT_BODY
        currentNotificationId = notificationId

        NabdaChannels.ensureCreatedOnce(this)
        val notification = buildSilentNotification(notificationId, title, body)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, notificationId, notification, fgsType)
            isForeground = true
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot enter foreground for salawat playback", e)
            stopPlayback(removeNotification = false)
            return START_NOT_STICKY
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Foreground start rejected for salawat playback", e)
            stopPlayback(removeNotification = false)
            return START_NOT_STICKY
        }

        startSalawatPlayback()
        return START_NOT_STICKY
    }

    private fun startSalawatPlayback() {
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        releasePlayer()
        abandonFocus()

        val generation = ++playbackGeneration
        mainHandler.postDelayed(safetyTimeoutRunnable, SAFETY_TIMEOUT_MS)

        val attrs = buildAudioAttributes()
        val soundUri = NabdaChannels.soundFor(this, NabdaChannels.Kind.SALAWAT)

        serviceScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                preparePlayer(soundUri, attrs)
            }
            if (generation != playbackGeneration) {
                runCatching { prepared?.release() }
                return@launch
            }
            if (prepared == null) {
                stopPlayback(removeNotification = false)
                return@launch
            }
            mediaPlayer = prepared
            prepared.setOnCompletionListener { mp ->
                if (mp === mediaPlayer) {
                    stopPlayback(removeNotification = false)
                }
            }
            prepared.setOnErrorListener { mp, what, extra ->
                Log.w(TAG, "MediaPlayer error during salawat playback (what=$what, extra=$extra)")
                if (mp === mediaPlayer) {
                    stopPlayback(removeNotification = false)
                }
                true
            }
            requestTransientFocus(attrs)
            try {
                prepared.start()
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Failed to start salawat MediaPlayer", e)
                stopPlayback(removeNotification = false)
            }
        }
    }

    private fun preparePlayer(uri: Uri, attrs: AudioAttributes): MediaPlayer? {
        createPlayerFromUri(uri, attrs)?.let { return it }
        return createPlayerFromFallbackRaw(attrs)
    }

    private fun createPlayerFromUri(uri: Uri, attrs: AudioAttributes): MediaPlayer? {
        if (uri == Uri.EMPTY) return null
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(attrs)
            mp.setDataSource(this, uri)
            mp.isLooping = false
            mp.prepare()
            mp
        } catch (e: Exception) {
            Log.w(TAG, "Cannot open salawat sound URI $uri, falling back to default", e)
            runCatching { mp.release() }
            null
        }
    }

    private fun createPlayerFromFallbackRaw(attrs: AudioAttributes): MediaPlayer? {
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(attrs)
            resources.openRawResourceFd(R.raw.salawat_1).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.isLooping = false
            mp.prepare()
            mp
        } catch (e: Exception) {
            Log.w(TAG, "Cannot open fallback salawat_1 sound", e)
            runCatching { mp.release() }
            null
        }
    }

    private fun buildAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun requestTransientFocus(attrs: AudioAttributes) {
        abandonFocus()
        val manager = audioManager ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(
                { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS ||
                        change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    ) {
                        stopPlayback(removeNotification = false)
                    }
                },
                mainHandler
            )
            .build()
        val result = runCatching { manager.requestAudioFocus(request) }
            .getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            audioFocusRequest = request
        }
    }

    private fun abandonFocus() {
        val request = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(request) }
    }

    private fun releasePlayer() {
        val mp = mediaPlayer ?: return
        mediaPlayer = null
        runCatching { mp.setOnCompletionListener(null) }
        runCatching { mp.setOnErrorListener(null) }
        runCatching { if (mp.isPlaying) mp.stop() }
        runCatching { mp.release() }
    }

    private fun stopPlayback(removeNotification: Boolean, cancelNotificationId: Int? = null) {
        playbackGeneration++
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        releasePlayer()
        abandonFocus()
        if (isForeground) {
            isForeground = false
            val stopFlags = if (removeNotification) {
                ServiceCompat.STOP_FOREGROUND_REMOVE
            } else {
                ServiceCompat.STOP_FOREGROUND_DETACH
            }
            ServiceCompat.stopForeground(this, stopFlags)
        }
        if (removeNotification && cancelNotificationId != null) {
            NotificationManagerCompat.from(this).cancel(cancelNotificationId)
        }
        stopSelf()
    }

    private fun buildSilentNotification(notificationId: Int, title: String, body: String): Notification {
        val channelId = NabdaChannels.resolve(this, NabdaChannels.Kind.SALAWAT)
        val openApp = PendingIntent.getActivity(
            this,
            notificationId,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPendingIntent = PendingIntent.getService(
            this,
            notificationId,
            Intent(this, SalawatPlayerService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(NOTIFICATION_TIMEOUT_MS)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "إيقاف", stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        playbackGeneration++
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        serviceScope.cancel()
        releasePlayer()
        abandonFocus()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SalawatPlayerService"
        private const val PREFIX = "io.github.drahmedabdulrahman10_alt.nabda"

        const val ACTION_PLAY = "$PREFIX.ACTION_SALAWAT_PLAY"
        const val ACTION_STOP = "$PREFIX.ACTION_SALAWAT_STOP"

        private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_BODY = "extra_body"

        const val DEFAULT_TITLE = "الصلاة على النبي ﷺ"
        const val DEFAULT_BODY = "اللهم صلِّ وسلم على نبينا محمد"

        private const val NOTIFICATION_TIMEOUT_MS = 60_000L
        private const val SAFETY_TIMEOUT_MS = 3 * 60 * 1000L

        fun shouldUsePlayer(settings: UserSettings): Boolean =
            settings.salawatEnabled && settings.loudSalawat && settings.salawatAudibleOnSilent

        /**
         * Attempts to start the foreground player service. Returns false when Android blocks the
         * foreground service start so callers can fall back to posting on the channel directly.
         */
        fun tryStart(
            context: Context,
            notificationId: Int = NabdaNotificationEngine.REQUEST_SALAWAT,
            title: String = DEFAULT_TITLE,
            body: String = DEFAULT_BODY
        ): Boolean {
            val intent = Intent(context, SalawatPlayerService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: SecurityException) {
                Log.w(TAG, "Cannot start salawat player service", e)
                false
            } catch (e: IllegalStateException) {
                // Covers ForegroundServiceStartNotAllowedException (API 31+) and background start restrictions.
                Log.w(TAG, "Foreground service start not allowed for salawat", e)
                false
            }
        }
    }
}
