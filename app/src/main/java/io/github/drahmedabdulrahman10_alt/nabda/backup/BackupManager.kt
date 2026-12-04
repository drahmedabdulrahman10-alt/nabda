package io.github.drahmedabdulrahman10_alt.nabda.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.widget.TodayWidgetProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A backup step that failed, with a message ready to show the user. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Backup files in a folder the user picks (Storage Access Framework, so it can be Google Drive).
 * The folder, how often to back up and when it last happened live in device-only prefs: the
 * folder permission belongs to this phone and must not come back with a cloud restore.
 */
object BackupManager {

    const val NEVER = "never"
    const val DAILY = "daily"
    const val WEEKLY = "weekly"
    const val MONTHLY = "monthly"
    const val KEEP_BACKUPS = 5
    private const val KEEP_SAFETY = 3

    private const val PREFS = "nabda_backup"
    private const val KEY_FOLDER = "folder"
    private const val KEY_FREQUENCY = "frequency"
    private const val KEY_LAST = "last_backup"
    private const val KEY_ERROR = "last_error"

    private const val BACKUP_PREFIX = "nabda-backup-"
    private const val SAFETY_PREFIX = "nabda-safety-"
    private const val MIME = "application/json"
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    // The midnight alarm fires a few seconds either side of the same time each day, so a period that
    // is a hair short of a full day must still count, or "daily" would only run every other day.
    private const val DUE_SLACK_MS = 60 * 60 * 1000L

    // A wrong file picked with "*/*" (a video, say) must not be read whole into memory.
    private const val MAX_FILE_BYTES = 32L * 1024 * 1024

    private const val MSG_NO_FOLDER = "اختار فولدر للنسخ الأول"
    private const val MSG_PERMISSION = "مفيش صلاحية على فولدر النسخ، اختاره تاني"
    private const val MSG_SAVE_FAILED = "مقدرناش نحفظ النسخة"
    private const val MSG_BAD_FILE = "الملف ده مش نسخة من نَبضة"
    private const val MSG_SAFETY_FAILED = "مقدرناش نعمل نسخة من البيانات الحالية، فما استرجعناش حاجة"
    private const val MSG_RESTORE_FAILED = "مقدرناش نسترجع النسخة"

    /** One backup or restore at a time, so an automatic run never races a tap. */
    private val lock = Mutex()

    private val _revision = MutableStateFlow(0)

    /** Goes up whenever the stored state changes, so the settings screen reads it again. */
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun changed() = _revision.update { it + 1 }

    fun folderUri(context: Context): Uri? = prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse)

    fun frequency(context: Context): String =
        prefs(context).getString(KEY_FREQUENCY, WEEKLY)?.takeIf { it in listOf(NEVER, DAILY, WEEKLY, MONTHLY) } ?: WEEKLY

    fun lastBackupAt(context: Context): Long = prefs(context).getLong(KEY_LAST, 0L)

    fun lastError(context: Context): String? = prefs(context).getString(KEY_ERROR, null)

    /** True when backups run by themselves: a folder is set and the frequency isn't "never". */
    fun isAutoOn(context: Context): Boolean = frequency(context) != NEVER && folderUri(context) != null

    fun setFrequency(context: Context, frequency: String) {
        prefs(context).edit().putString(KEY_FREQUENCY, frequency).apply()
        changed()
        armSchedule(context)
    }

    /** Keeps access to [treeUri] across restarts and drops the old folder's. False if not granted. */
    fun setFolder(context: Context, treeUri: Uri): Boolean {
        val resolver = context.contentResolver
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.takePersistableUriPermission(treeUri, flags)
        } catch (e: SecurityException) {
            return false
        }
        val previous = folderUri(context)
        if (previous != null && previous != treeUri) {
            try {
                resolver.releasePersistableUriPermission(previous, flags)
            } catch (e: SecurityException) {
                // Already gone; nothing to release.
            }
        }
        prefs(context).edit().putString(KEY_FOLDER, treeUri.toString()).remove(KEY_ERROR).apply()
        changed()
        armSchedule(context)
        return true
    }

    /** The picked folder's name as the file manager shows it, or null if it can't be read. */
    fun folderName(context: Context): String? {
        val tree = folderUri(context) ?: return null
        return try {
            val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            context.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            null
        }
    }

    /** The midnight alarm also runs automatic backups, so keep it set while they are on. */
    fun armSchedule(context: Context) {
        if (isAutoOn(context)) TodayWidgetProvider.scheduleMidnight(context.applicationContext)
    }

    /** Pure: whether a backup is due at [now] after one made at [last] (0 = never). */
    fun isDue(now: Long, last: Long, frequency: String): Boolean {
        val period = when (frequency) {
            DAILY -> DAY_MS
            WEEKLY -> 7 * DAY_MS
            MONTHLY -> 30 * DAY_MS
            else -> return false
        }
        if (last <= 0L) return true
        // The clock was set back past the last backup: don't wait for it to catch up.
        if (last > now) return true
        return now - last >= period - DUE_SLACK_MS
    }

    /** Writes a backup file to the chosen folder and keeps only the newest [KEEP_BACKUPS]. */
    suspend fun backupNow(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        lock.withLock { backupLocked(app) }
    }

    private suspend fun backupLocked(app: Context): Result<String> {
        val result = try {
            val tree = usableFolder(app)
            val data = RepositoryModule.provideNabdaRepository(app).exportBackup()
                .getOrElse { throw BackupException(MSG_SAVE_FAILED, it) }
            val name = fileName(BACKUP_PREFIX, data.createdAt)
            writeToTree(app, tree, name, BackupJson.toJson(data))
            pruneTree(app, tree, BACKUP_PREFIX, KEEP_BACKUPS)
            prefs(app).edit().putLong(KEY_LAST, data.createdAt).remove(KEY_ERROR).apply()
            Result.success(name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(asBackupError(e, MSG_SAVE_FAILED))
        }
        result.exceptionOrNull()?.let { prefs(app).edit().putString(KEY_ERROR, it.message).apply() }
        changed()
        return result
    }

    /** Backs up when a folder is set and the chosen period has passed; never throws. */
    suspend fun runIfDue(context: Context) {
        val app = context.applicationContext
        try {
            withContext(Dispatchers.IO) {
                // Checked under the lock: app start and the midnight alarm may both ask at once.
                lock.withLock {
                    if (folderUri(app) != null &&
                        isDue(System.currentTimeMillis(), lastBackupAt(app), frequency(app))
                    ) {
                        backupLocked(app) // records its own failure
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            prefs(app).edit().putString(KEY_ERROR, MSG_SAVE_FAILED).apply()
            changed()
        }
    }

    /** Reads and checks a picked file; fails with «الملف ده مش نسخة من نَبضة» if it isn't one. */
    suspend fun readBackup(context: Context, fileUri: Uri): Result<BackupData> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(fileUri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                    if (total > MAX_FILE_BYTES) throw IOException("File too large")
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            } ?: throw IOException("Cannot open file")
            Result.success(BackupJson.fromJson(bytes.toString(Charsets.UTF_8)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(BackupException(MSG_BAD_FILE, e))
        }
    }

    /**
     * Restores [data] over everything, after saving a safety copy of the current data (to the
     * folder, or inside the app when there is none). No safety copy, no restore.
     */
    suspend fun restore(context: Context, data: BackupData): Result<Unit> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        lock.withLock {
            try {
                writeSafetyCopy(app)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withLock Result.failure(BackupException(MSG_SAFETY_FAILED, e))
            }
            // Once the safety copy exists, finish the job even if the screen that asked goes away.
            withContext(NonCancellable) {
                // A running session points at a task that may not exist after the restore.
                if (FocusTimer.state.value != null) FocusTimer.stop(app)
                val restored = RepositoryModule.provideNabdaRepository(app).restoreBackup(data)
                if (restored.isFailure) {
                    return@withContext Result.failure(BackupException(MSG_RESTORE_FAILED, restored.exceptionOrNull()))
                }
                // The app also reacts to the data changing; do it now as well so nothing waits on that.
                try {
                    NabdaNotificationEngine.rescheduleAll(app)
                    TodayWidgetProvider.update(app)
                } catch (e: Exception) {
                    // The data is restored; alarms and the widget catch up on the next change.
                }
                changed()
                Result.success(Unit)
            }
        }
    }

    private suspend fun writeSafetyCopy(app: Context) {
        val data = RepositoryModule.provideNabdaRepository(app).exportBackup().getOrThrow()
        val json = BackupJson.toJson(data)
        val name = fileName(SAFETY_PREFIX, data.createdAt)
        val tree = try {
            usableFolder(app)
        } catch (e: BackupException) {
            null
        }
        if (tree != null) {
            try {
                writeToTree(app, tree, name, json)
                pruneTree(app, tree, SAFETY_PREFIX, KEEP_SAFETY)
                return
            } catch (e: Exception) {
                // Folder unreachable right now: keep the safety copy inside the app instead.
            }
        }
        val dir = File(app.filesDir, "backups")
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Cannot create ${dir.path}")
        // Two restores in the same minute must not overwrite the first (older, more precious) copy.
        var file = File(dir, name)
        var n = 1
        while (file.exists()) file = File(dir, name.removeSuffix(".json") + "-${n++}.json")
        file.writeText(json, Charsets.UTF_8)
        dir.listFiles { f -> f.isFile && f.name.startsWith(SAFETY_PREFIX) }
            ?.sortedByDescending { it.name }
            ?.drop(KEEP_SAFETY)
            ?.forEach { it.delete() }
    }

    /** The folder, if it is set and we can still write to it. */
    private fun usableFolder(app: Context): Uri {
        val tree = folderUri(app) ?: throw BackupException(MSG_NO_FOLDER)
        val granted = app.contentResolver.persistedUriPermissions.any {
            it.uri == tree && it.isReadPermission && it.isWritePermission
        }
        if (!granted) throw BackupException(MSG_PERMISSION)
        return tree
    }

    private fun fileName(prefix: String, at: Long): String =
        prefix + SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date(at)) + ".json"

    private fun writeToTree(app: Context, tree: Uri, name: String, text: String) {
        val resolver = app.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val doc = DocumentsContract.createDocument(resolver, parent, MIME, name)
            ?: throw IOException("createDocument returned null")
        try {
            val stream = resolver.openOutputStream(doc, "w") ?: throw IOException("No output stream")
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        } catch (e: Exception) {
            // Don't leave a half-written file that looks like a good backup.
            try {
                DocumentsContract.deleteDocument(resolver, doc)
            } catch (ignored: Exception) {
            }
            throw e
        }
    }

    /** Deletes all but the newest [keep] files named [prefix]…; the names sort by date. */
    private fun pruneTree(app: Context, tree: Uri, prefix: String, keep: Int) {
        val resolver = app.contentResolver
        try {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val files = resolver.query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        val name = c.getString(1) ?: continue
                        if (name.startsWith(prefix)) add(id to name)
                    }
                }
            }.orEmpty()
            for ((id, _) in files.sortedByDescending { it.second }.drop(keep)) {
                try {
                    DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id))
                } catch (e: Exception) {
                    // One stubborn old file shouldn't fail a backup that was written fine.
                }
            }
        } catch (e: Exception) {
            // Listing failed: the new file is saved, old ones simply stay for now.
        }
    }

    private fun asBackupError(e: Exception, fallback: String): BackupException = when (e) {
        is BackupException -> e
        is SecurityException -> BackupException(MSG_PERMISSION, e)
        else -> BackupException(fallback, e)
    }
}
