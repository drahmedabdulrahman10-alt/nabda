package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarKind
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarNav
import io.github.drahmedabdulrahman10_alt.nabda.azkar.tab
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.FixedTaskStatusUi
import androidx.compose.runtime.rememberUpdatedState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun TaskRow(
    task: DailyTask,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onPostpone: () -> Unit,
    onCyclePriority: () -> Unit,
    modifier: Modifier = Modifier,
    hapticFeedback: Boolean = true,
    swipeEnabled: Boolean = true,
    dragModifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1f else 0.6f,
        animationSpec = spring(dampingRatio = 0.30f, stiffness = 600f),
        label = "task_check_pop"
    )
    // The swipe state keeps its first callback, so read the latest actions (and task) through these.
    val currentDelete by rememberUpdatedState(onDelete)
    val currentPostpone by rememberUpdatedState(onPostpone)
    val swipeState = rememberSwipeToDismissBoxState()
    // Kept stable: the box runs this again whenever the callback itself changes.
    val onDismiss = remember {
        { value: SwipeToDismissBoxValue ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> currentPostpone()
                SwipeToDismissBoxValue.EndToStart -> currentDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
        }
    }
    SwipeToDismissBox(
        state = swipeState,
        enableDismissFromStartToEnd = swipeEnabled,
        enableDismissFromEndToStart = swipeEnabled,
        onDismiss = onDismiss,
        modifier = modifier.then(dragModifier).padding(vertical = 3.dp),
        backgroundContent = {
            val toEnd = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val toStart = swipeState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toStart) Arrangement.End else Arrangement.Start,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            toEnd -> MaterialTheme.colorScheme.tertiaryContainer
                            toStart -> MaterialTheme.colorScheme.errorContainer
                            else -> Color.Transparent
                        },
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp)
            ) {
                if (toEnd) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("لليوم التالي", style = MaterialTheme.typography.labelLarge)
                } else if (toStart) {
                    Text("حذف", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.DeleteOutline, contentDescription = null)
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .heightIn(min = 52.dp)
                    .padding(end = 14.dp)
            ) {
                IconButton(
                    onClick = {
                        if (!task.isCompleted && hapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        }
                        onToggle()
                    }
                ) {
                    if (task.isCompleted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = checkScale
                                    scaleY = checkScale
                                }
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "إلغاء الإنجاز",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Outlined.Circle,
                            contentDescription = "تمييز كمنجزة",
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                    )
                    if (task.pomodoroPlanned > 0 || task.pomodoroDone > 0) {
                        Text(
                            text = "⏱ ${task.pomodoroDone}/${maxOf(task.pomodoroPlanned, task.pomodoroDone)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val reminderText = reminderPrayerLabel(task.reminderPrayer)
                    ?: task.reminderMinuteOfDay?.let(::formatClock)
                if (!task.isCompleted && reminderText != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Default.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = reminderText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!task.isCompleted && task.priorityEnum != TaskPriority.MEDIUM) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (task.priorityEnum == TaskPriority.HIGH) "مهمة" else "لاحقًا",
                        style = MaterialTheme.typography.labelSmall,
                        color = priorityColor(task.priorityEnum)
                    )
                }
                if (!task.isCompleted) {
                    // Tapping the dot steps the priority: مهمة → عادية → لاحقًا → مهمة.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClickLabel = "تغيير الأولوية", onClick = onCyclePriority)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(priorityColor(task.priorityEnum), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyChips(
    items: List<FixedTaskStatusUi>,
    onToggle: (FixedTaskStatusUi) -> Unit,
    hapticFeedback: Boolean = true
) {
    if (items.isEmpty()) {
        Text(
            text = "أضف ما تكرره كل يوم (تمرين، قراءة، وِرد) من «إدارة».",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val haptic = LocalHapticFeedback.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (item in items) {
            key(item.fixedTask.id) {
                // «أذكار الصباح» / «أذكار المساء» not done yet: ▶ opens the azkar to read and count.
                val azkar = if (item.isCompletedOnSelectedDay) null else AzkarKind.forTaskTitle(item.fixedTask.title)
                val checkScale by animateFloatAsState(
                    targetValue = if (item.isCompletedOnSelectedDay) 1f else 0.6f,
                    animationSpec = spring(dampingRatio = 0.30f, stiffness = 600f),
                    label = "daily_chip_check_pop"
                )
                FilterChip(
                    selected = item.isCompletedOnSelectedDay,
                    onClick = {
                        if (azkar != null) {
                            AzkarNav.open(azkar.tab())
                        } else {
                            if (!item.isCompletedOnSelectedDay && hapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            }
                            onToggle(item)
                        }
                    },
                    label = { Text(item.fixedTask.title) },
                    leadingIcon = if (azkar != null) {
                        {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "ابدأ",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else if (item.isCompletedOnSelectedDay) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(FilterChipDefaults.IconSize)
                                    .graphicsLayer {
                                        scaleX = checkScale
                                        scaleY = checkScale
                                    }
                            )
                        }
                    } else {
                        null
                    },
                    trailingIcon = if (item.currentStreakDays >= 2) {
                        {
                            Text(
                                text = "🔥 ${item.currentStreakDays}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        null
                    },
                    border = if (item.isWarningActive && !item.isCompletedOnSelectedDay) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    } else if (azkar != null) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = item.isCompletedOnSelectedDay
                        )
                    }
                )
            }
        }
    }
}
