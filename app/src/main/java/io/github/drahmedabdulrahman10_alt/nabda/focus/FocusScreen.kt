package io.github.drahmedabdulrahman10_alt.nabda.focus

import io.github.drahmedabdulrahman10_alt.nabda.util.minutesLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.sessionsLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatCountdown
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * Full-screen focus timer. With no session running for [task] it first asks how many sessions to
 * plan; afterwards it shows the countdown. Leaving the screen keeps the timer going.
 */
@Composable
fun FocusScreen(
    task: DailyTask?,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val state by FocusTimer.state.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                Text("جلسة تركيز", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, contentDescription = "أوقات الجلسات") }
            }

            val running = state
            if (running == null || (task != null && running.taskId != task.id)) {
                if (task != null) {
                    PlanSessions(task = task, otherRunning = running) { planned ->
                        FocusTimer.start(context, task.id, task.title, planned, task.pomodoroDone)
                    }
                }
            } else {
                Running(running)
            }
        }
    }

    if (showSettings) {
        FocusSettingsDialog(
            initial = FocusTimer.settings(context),
            onDismiss = { showSettings = false },
            onSave = {
                FocusTimer.saveSettings(context, it)
                showSettings = false
            }
        )
    }
}

@Composable
private fun PlanSessions(task: DailyTask, otherRunning: FocusState?, onStart: (Int) -> Unit) {
    val context = LocalContext.current
    val revision by FocusTimer.settingsRevision.collectAsStateWithLifecycle()
    val settings = remember(revision) { FocusTimer.settings(context) }
    var planned by remember(task.id) {
        mutableStateOf(maxOf(task.pomodoroPlanned, task.pomodoroDone + 1, 1).coerceAtMost(20))
    }
    Spacer(Modifier.height(32.dp))
    Text(task.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    if (task.pomodoroDone > 0) {
        Text(
            "أنجزت ${sessionsLabel(task.pomodoroDone)} لهذه المهمة",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(32.dp))
    Text("كم جلسة تحتاج؟", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { planned-- }, enabled = planned > maxOf(1, task.pomodoroDone + 1)) {
            Icon(Icons.Default.Remove, contentDescription = "أقل")
        }
        Text("$planned", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
        IconButton(onClick = { planned++ }, enabled = planned < 20) {
            Icon(Icons.Default.Add, contentDescription = "أكثر")
        }
    }
    Text(
        "كل جلسة ${minutesLabel(settings.focusMinutes)}، وبعدها راحة ${minutesLabel(settings.breakMinutes)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(32.dp))
    if (otherRunning != null) {
        Text(
            "سيتوقف مؤقت «${otherRunning.title}»",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(8.dp))
    }
    Button(onClick = { onStart(planned) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Text("ابدأ", modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun Running(s: FocusState) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(s, lifecycleOwner) {
        now = System.currentTimeMillis()
        // Only a running phase counts down; paused or waiting shows a fixed time. The clock shows
        // whole seconds, so wake once a second, just as the shown second changes, and only while
        // the screen can be seen.
        if (s.endsAt == 0L) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                val left = s.remaining(now)
                if (left <= 0L) break
                delay(nextSecondDelay(left))
            }
        }
    }
    val remaining = s.remaining(now)
    val fraction = if (s.phase == FocusPhase.READY) 0f else (remaining.toFloat() / s.phaseMillis.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val isBreak = s.phase == FocusPhase.BREAK || s.phase == FocusPhase.LONG_BREAK
    val ringColor = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Spacer(Modifier.height(12.dp))
    Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(ringColor, -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (s.phase == FocusPhase.READY) "—" else formatCountdown(remaining),
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when (s.phase) {
                    FocusPhase.FOCUS -> "تركيز"
                    FocusPhase.BREAK -> "راحة قصيرة"
                    FocusPhase.LONG_BREAK -> "راحة طويلة"
                    FocusPhase.READY -> "انتهت الراحة"
                } + if (s.isPaused) " • متوقف" else "",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("جلسة ${s.session} من ${s.planned}", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 10.dp)) {
        repeat(s.planned.coerceAtMost(12)) { i ->
            val filled = i < s.session - (if (s.phase == FocusPhase.FOCUS) 1 else 0)
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
    Spacer(Modifier.height(20.dp))
    if (s.phase == FocusPhase.READY) {
        Button(onClick = { FocusTimer.startNextFocus(context) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("ابدأ الجلسة ${s.session + 1}")
        }
        TextButton(onClick = { FocusTimer.stop(context) }) { Text("إنهاء") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { FocusTimer.stop(context) }) { Text("إنهاء") }
            Button(onClick = { if (s.isPaused) FocusTimer.resume(context) else FocusTimer.pause(context) }) {
                Icon(if (s.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                Text(if (s.isPaused) "استئناف" else "إيقاف مؤقت", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(onClick = { FocusTimer.skip(context) }) { Text("تخطي") }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        "يمكنك الخروج من هذه الشاشة؛ المؤقت يستمر ويظهر في الإشعارات.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun FocusSettingsDialog(initial: FocusSettings, onDismiss: () -> Unit, onSave: (FocusSettings) -> Unit) {
    var focus by remember { mutableStateOf(initial.focusMinutes) }
    var short by remember { mutableStateOf(initial.breakMinutes) }
    var long by remember { mutableStateOf(initial.longBreakMinutes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("أوقات الجلسات") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MinutesRow("التركيز", focus, 5, 120, step = 5) { focus = it }
                MinutesRow("الراحة القصيرة", short, 1, 30, step = 1) { short = it }
                MinutesRow("الراحة الطويلة (كل 4 جلسات)", long, 5, 60, step = 5) { long = it }
            }
        },
        confirmButton = { Button(onClick = { onSave(FocusSettings(focus, short, long)) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun MinutesRow(label: String, value: Int, min: Int, max: Int, step: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, enabled = value > min) {
            Icon(Icons.Default.Remove, contentDescription = "أقل")
        }
        Text("$value د", fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, enabled = value < max) {
            Icon(Icons.Default.Add, contentDescription = "أكثر")
        }
    }
}

/** Milliseconds until the whole seconds left of [remainingMillis] next go down (1..1000). */
internal fun nextSecondDelay(remainingMillis: Long): Long = remainingMillis % 1000 + 1
