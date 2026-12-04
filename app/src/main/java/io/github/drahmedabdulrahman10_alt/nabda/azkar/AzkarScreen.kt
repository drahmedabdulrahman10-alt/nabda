package io.github.drahmedabdulrahman10_alt.nabda.azkar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AmiriFontFamily
import io.github.drahmedabdulrahman10_alt.nabda.util.timesLabel
import kotlinx.coroutines.launch

/**
 * The morning and evening azkar, one card at a time: a tap on the card counts (no vibration), a
 * finished card folds into a ✓ line, and finishing the last one marks the daily task done. Plus a
 * free masbaha. Drawn over the whole app, like the focus screen.
 */
@Composable
fun AzkarScreen(tab: AzkarTab, onTab: (AzkarTab) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val progress = remember { AzkarProgress(context) }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 8.dp)
                ) {
                    val tabs = listOf(AzkarTab.MORNING to "الصباح", AzkarTab.EVENING to "المساء", AzkarTab.MASBAHA to "المسبحة")
                    tabs.forEachIndexed { index, (t, label) ->
                        SegmentedButton(
                            selected = tab == t,
                            onClick = { onTab(t) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size)
                        ) { Text(label) }
                    }
                }
                when (tab) {
                    AzkarTab.MORNING -> AzkarList(AzkarKind.MORNING, progress, onClose)
                    AzkarTab.EVENING -> AzkarList(AzkarKind.EVENING, progress, onClose)
                    AzkarTab.MASBAHA -> Masbaha(progress, onClose)
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, trailing: String?, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 16.dp)) {
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AzkarList(kind: AzkarKind, progress: AzkarProgress, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val list = AzkarData.list(kind)
    val counts = remember(kind) { mutableStateMapOf<String, Int>().apply { putAll(progress.counts(kind)) } }
    // What happened to the daily task once the list was finished: null = not yet.
    var marked by remember(kind) { mutableStateOf<Boolean?>(null) }
    val done = AzkarCounting.doneCount(list, counts)
    val current = AzkarCounting.currentIndex(list, counts)

    fun markTask() {
        scope.launch { marked = markAzkarTaskDone(context.applicationContext, kind) }
    }

    Header(kind.titleAr, "$done من ${list.size}", onClose)
    LinearProgressIndicator(
        progress = { done / list.size.toFloat() },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    )

    val listState = rememberLazyListState()
    // Keep the card being counted in view, with the line just finished above it.
    LaunchedEffect(kind, current) {
        if (current > 0) listState.animateScrollToItem(current - 1)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(list, key = { _, z -> z.key }) { index, zikr ->
            val count = counts[zikr.key] ?: 0
            when {
                count >= zikr.count -> DoneLine(zikr)
                index == current -> ZikrCard(zikr, count) {
                    val next = AzkarCounting.tap(zikr, counts)
                    counts[zikr.key] = next
                    progress.save(kind, zikr.key, next)
                    if (next >= zikr.count && AzkarCounting.currentIndex(list, counts) == -1) markTask()
                }
                index == current + 1 -> NextLine(zikr)
                else -> Unit
            }
        }
        item(key = "end") {
            if (current == -1) {
                FinishedCard(kind, marked) {
                    counts.clear()
                    progress.reset(kind)
                    marked = null
                }
            } else {
                OutlinedButton(
                    onClick = {
                        list.forEach { z ->
                            counts[z.key] = z.count
                            progress.save(kind, z.key, z.count)
                        }
                        markTask()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) { Text("خلّصتها — علّمها منجزة") }
            }
        }
    }
}

@Composable
private fun DoneLine(zikr: Zikr) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = zikr.title + if (zikr.count > 1) " · ${timesLabel(zikr.count)}" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NextLine(zikr: Zikr) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = zikr.text,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun ZikrCard(zikr: Zikr, count: Int, onTap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier
                .clickable(onClickLabel = "عُدّ", onClick = onTap)
                .padding(16.dp)
        ) {
            Text(
                text = zikr.text,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily, lineHeight = 44.sp),
                fontSize = 22.sp
            )
            Text(
                text = timesLabel(zikr.count) + " · " + zikr.note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(
                    "المس الكارت للعدّ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(86.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            count.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Text(
                            "من ${zikr.count}",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedCard(kind: AzkarKind, marked: Boolean?, onStartOver: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
            Text("تقبّل الله ✓", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            val line = when (marked) {
                true -> "اتعلّمت «${kind.taskTitle}» منجزة في المهام اليومية"
                false -> "خلصت ${kind.titleAr} النهارده"
                null -> null
            }
            if (line != null) {
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            // Reading them again does not undo the daily task.
            TextButton(onClick = onStartOver) { Text("ابدأ من الأول") }
        }
    }
}

@Composable
private fun Masbaha(progress: AzkarProgress, onClose: () -> Unit) {
    var count by remember { mutableIntStateOf(progress.masbaha) }
    Header("المسبحة", null, onClose)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(240.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClickLabel = "عُدّ") {
                    count++
                    progress.masbaha = count
                }
        ) {
            Text(count.toString(), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 64.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text("المس الدايرة للعدّ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = {
                count = 0
                progress.masbaha = 0
            },
            enabled = count > 0
        ) { Text("صفّر العدّاد") }
    }
}
