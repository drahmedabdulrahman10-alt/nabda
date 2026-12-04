package io.github.drahmedabdulrahman10_alt.nabda

import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ShowMessages
import android.Manifest
import android.app.Activity
import android.content.Context
import android.os.Build
import android.content.Intent
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarKind
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarNav
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarScreen
import io.github.drahmedabdulrahman10_alt.nabda.azkar.tab
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.Notifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.ContactsScreen
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.FixedTasksScreen
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.FocusPickDialog
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.GoalsScreen
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.QuotesScreen
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.SettingsScreen
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.TodayScreen
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusScreen
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.WeekAssistantDialog
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.WeekGoalsSection
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.TaskSheetHost
import io.github.drahmedabdulrahman10_alt.nabda.ui.screens.rememberTaskActions
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.BulkScheduleImportDialog
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.InteractiveCalendarView
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.NabdaTheme
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.GoalsViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.SettingsViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.WeeksDashboardData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.WeeksDashboardViewModel
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.widget.TodayWidgetProvider
import java.util.Date
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Screens of the app. The first four are the bottom tabs; the rest open from "المزيد". */
enum class NabdaDestination(val titleAr: String, val icon: ImageVector, val parent: NabdaDestination? = null) {
    TODAY("اليوم", Icons.Default.Today),
    CALENDAR("التقويم", Icons.Default.CalendarMonth),
    DAILY("اليومية", Icons.Default.Repeat),
    MORE("المزيد", Icons.Default.MoreHoriz),
    KINSHIP("صلة الرحم", Icons.Default.Favorite, MORE),
    AZKAR("الأذكار والمسبحة", Icons.Default.WbTwilight, MORE),
    QUOTES("الحِكم والاقتباسات", Icons.Default.FormatQuote, MORE),
    GOALS("الأهداف", Icons.Default.Flag, MORE),
    IMPORT("استيراد جدول", Icons.Default.Download, MORE),
    SETTINGS("الإعدادات", Icons.Default.Settings, MORE)
}

private val bottomTabs = listOf(
    NabdaDestination.TODAY,
    NabdaDestination.CALENDAR,
    NabdaDestination.DAILY,
    NabdaDestination.MORE
)

class MainActivity : ComponentActivity() {
    // Bumped each time the widget's + button opens the app, so the quick-add field gets focus.
    private var quickAddRequest by mutableIntStateOf(0)
    // Bumped by the tomorrow launcher shortcut so "اليوم" opens on tomorrow's tasks.
    private var tomorrowRequest by mutableIntStateOf(0)
    // Bumped by the start-focus launcher shortcut when no focus session is already running.
    private var focusPickRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && intent?.action == TodayWidgetProvider.ACTION_QUICK_ADD) quickAddRequest++
        if (savedInstanceState == null && intent?.action == ACTION_TOMORROW) tomorrowRequest++
        val openFocus = savedInstanceState == null && intent?.getBooleanExtra(FocusTimer.EXTRA_OPEN_FOCUS, false) == true
        val startFocus = savedInstanceState == null && intent?.action == ACTION_START_FOCUS
        // The saved focus session is read off the main thread; open its screen once it is in.
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { FocusTimer.load(applicationContext) }
            if (openFocus) FocusTimer.openScreen(null)
            if (startFocus) handleStartFocus()
        }
        if (savedInstanceState == null) openAzkarFrom(intent)
        setContent { NabdaApp(quickAddRequest, tomorrowRequest, focusPickRequest) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(FocusTimer.EXTRA_OPEN_FOCUS, false)) FocusTimer.openScreen(null)
        if (intent.action == TodayWidgetProvider.ACTION_QUICK_ADD) quickAddRequest++
        if (intent.action == ACTION_TOMORROW) tomorrowRequest++
        if (intent.action == ACTION_START_FOCUS) handleStartFocus()
        openAzkarFrom(intent)
    }

    /** Resumes the running focus session, or asks which of today's tasks to focus on. */
    private fun handleStartFocus() {
        if (FocusTimer.state.value != null) FocusTimer.openScreen(null)
        else focusPickRequest++
    }

    /** The azkar notification opens its azkar; the prayer widget opens the azkar for the current hour. */
    private fun openAzkarFrom(intent: Intent?) {
        if (intent?.action == ACTION_AZKAR_NOW) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            AzkarNav.open(AzkarKind.forHour(hour).tab())
            return
        }
        AzkarKind.fromId(intent?.getStringExtra(AzkarNav.EXTRA_OPEN_AZKAR))?.let { AzkarNav.open(it.tab()) }
    }

    companion object {
        const val ACTION_START_FOCUS = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_START_FOCUS"
        const val ACTION_TOMORROW = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_TOMORROW"
        const val ACTION_AZKAR_NOW = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_AZKAR_NOW"
    }
}

@Composable
private inline fun <reified VM : androidx.lifecycle.ViewModel> nabdaViewModel(
    crossinline create: (io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository) -> VM
): VM = viewModel(
    factory = viewModelFactory {
        initializer { create(RepositoryModule.provideNabdaRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NabdaApp(
    quickAddRequest: Int = 0,
    tomorrowRequest: Int = 0,
    focusPickRequest: Int = 0
) {
    val context = LocalContext.current
    val repository = remember { RepositoryModule.provideNabdaRepository(context.applicationContext) }
    // The last look is remembered in plain prefs so a cold start opens straight in it, without a
    // flash of the default theme while the database loads.
    val lookPrefs = remember { context.getSharedPreferences("nabda_prefs", Context.MODE_PRIVATE) }
    val look by remember {
        repository.observeUserSettings()
            .map { (it?.themeMode ?: "SYSTEM") to (it?.colorTheme ?: "NABDA") }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = (lookPrefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM") to
            (lookPrefs.getString("color_theme", "NABDA") ?: "NABDA")
    )
    val (themeMode, colorTheme) = look
    LaunchedEffect(look) {
        lookPrefs.edit().putString("theme_mode", themeMode).putString("color_theme", colorTheme).apply()
    }
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }

    AskForNotificationPermissionOnce()

    var destination by rememberSaveable { mutableStateOf(NabdaDestination.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notifier = remember { Notifier(snackbarHostState, scope) }

    val dailyViewModel = nabdaViewModel { DailyTasksViewModel(it) }
    var extraQuickAddRequest by remember { mutableIntStateOf(0) }

    // The widget's + button: show today on "اليوم" with the quick-add field focused.
    LaunchedEffect(quickAddRequest) {
        if (quickAddRequest > 0) {
            dailyViewModel.selectToday()
            destination = NabdaDestination.TODAY
        }
    }

    // The tomorrow launcher shortcut: show tomorrow on "اليوم".
    LaunchedEffect(tomorrowRequest) {
        if (tomorrowRequest > 0) {
            dailyViewModel.selectDay(ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, ArabicCalendarUtils.addDays(Date(), 1)))
            destination = NabdaDestination.TODAY
        }
    }

    fun navigate(target: NabdaDestination) {
        destination = target
    }

    // Back steps up one level (sub-screen → المزيد → اليوم) and only leaves the app from "اليوم".
    BackHandler(enabled = destination != NabdaDestination.TODAY) {
        destination = destination.parent ?: NabdaDestination.TODAY
    }

    // Status and navigation bar icons follow the app's day/night choice, not only the phone's.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    NabdaTheme(darkTheme = darkTheme, appTheme = AppTheme.fromId(colorTheme)) {
        CompositionLocalProvider(LocalNotifier provides notifier) {
            Scaffold(
                snackbarHost = {
                    // On "اليوم" lift the message above the quick-add bar so it never hides it.
                    SnackbarHost(
                        snackbarHostState,
                        modifier = Modifier
                            .imePadding()
                            .padding(bottom = if (destination == NabdaDestination.TODAY) 76.dp else 0.dp)
                    )
                },
                topBar = {
                    if (destination != NabdaDestination.TODAY) {
                        TopAppBar(
                            title = { Text(destination.titleFull()) },
                            navigationIcon = {
                                if (destination.parent != null) {
                                    IconButton(
                                        onClick = { destination = destination.parent ?: NabdaDestination.TODAY }
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                                    }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    NavigationBar {
                        for (tab in bottomTabs) {
                            NavigationBarItem(
                                selected = destination == tab || destination.parent == tab,
                                onClick = {
                                    if (tab == NabdaDestination.TODAY && destination == NabdaDestination.TODAY) {
                                        dailyViewModel.selectToday()
                                    }
                                    navigate(tab)
                                },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.titleAr, maxLines = 1) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    val wide = destination == NabdaDestination.CALENDAR
                    val contentModifier = if (wide) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    }
                    when (destination) {
                        NabdaDestination.TODAY -> {
                            val dailyState by dailyViewModel.uiState.collectAsStateWithLifecycle()
                            TodayScreen(
                                uiState = dailyState,
                                viewModel = dailyViewModel,
                                onOpenDailyManagement = { navigate(NabdaDestination.DAILY) },
                                onOpenSettings = { navigate(NabdaDestination.SETTINGS) },
                                focusQuickAddRequest = quickAddRequest + extraQuickAddRequest,
                                modifier = contentModifier.statusBarsPadding()
                            )
                        }
                        NabdaDestination.CALENDAR -> CalendarDestination(
                            dailyViewModel = dailyViewModel,
                            repository = repository,
                            onOpenDay = { dayId ->
                                dailyViewModel.selectDay(dayId)
                                navigate(NabdaDestination.TODAY)
                            },
                            modifier = contentModifier
                        )
                        NabdaDestination.DAILY -> {
                            val dailyState by dailyViewModel.uiState.collectAsStateWithLifecycle()
                            FixedTasksScreen(
                                uiState = dailyState,
                                viewModel = dailyViewModel,
                                modifier = contentModifier
                            )
                        }
                        // IMPORT opens as a dialog over المزيد, so it never becomes a screen of its own.
                        NabdaDestination.MORE, NabdaDestination.IMPORT, NabdaDestination.AZKAR ->
                            MoreScreen(onOpen = ::navigate, modifier = contentModifier)
                        NabdaDestination.KINSHIP -> {
                            val dailyState by dailyViewModel.uiState.collectAsStateWithLifecycle()
                            ContactsScreen(uiState = dailyState, viewModel = dailyViewModel, modifier = contentModifier)
                        }
                        NabdaDestination.QUOTES -> {
                            val dailyState by dailyViewModel.uiState.collectAsStateWithLifecycle()
                            QuotesScreen(uiState = dailyState, viewModel = dailyViewModel, modifier = contentModifier)
                        }
                        NabdaDestination.GOALS -> {
                            val goalsViewModel = nabdaViewModel { GoalsViewModel(it) }
                            val goalsState by goalsViewModel.uiState.collectAsStateWithLifecycle()
                            GoalsScreen(
                                uiState = goalsState,
                                viewModel = goalsViewModel,
                                modifier = contentModifier
                            )
                        }
                        NabdaDestination.SETTINGS -> {
                            val settingsViewModel = nabdaViewModel { SettingsViewModel(it) }
                            val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                settingsState = settingsState,
                                viewModel = settingsViewModel,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
            AzkarOverlay()
            FocusOverlay(repository)
            FocusPickHost(
                request = focusPickRequest,
                repository = repository,
                onOpenToday = {
                    dailyViewModel.selectToday()
                    destination = NabdaDestination.TODAY
                },
                onRequestQuickAdd = { extraQuickAddRequest++ }
            )
        }
    }
}

private fun NabdaDestination.titleFull(): String =
    if (this == NabdaDestination.DAILY) "المهام اليومية" else titleAr

@Composable
private fun CalendarDestination(
    dailyViewModel: DailyTasksViewModel,
    repository: io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository,
    onOpenDay: (String) -> Unit,
    modifier: Modifier
) {
    val weeksViewModel = nabdaViewModel { WeeksDashboardViewModel(it) }
    val weeksState by weeksViewModel.uiState.collectAsStateWithLifecycle()
    val data = (weeksState as? UiState.Success)?.data ?: WeeksDashboardData()
    ShowMessages(weeksViewModel.statusBannerMessage, weeksViewModel::clearStatusBanner)

    val userSettings by remember(repository) {
        repository.observeUserSettings()
    }.collectAsStateWithLifecycle(initialValue = null)
    var reflectionWeekStart by remember { mutableStateOf<Date?>(null) }
    var assistantWeekStart by remember { mutableStateOf<Date?>(null) }
    var openTask by remember { mutableStateOf<DailyTask?>(null) }
    val goalsViewModel = nabdaViewModel { GoalsViewModel(it) }
    val goalsState by goalsViewModel.uiState.collectAsStateWithLifecycle()
    val goalsData = (goalsState as? UiState.Success)?.data
    ShowMessages(goalsViewModel.message, goalsViewModel::clearMessage)
    val calendarTaskActions = rememberTaskActions(dailyViewModel)

    InteractiveCalendarView(
        tasksByDateKey = data.tasksByDateKey,
        onMoveTaskToDate = calendarTaskActions::moveTo,
        onToggleTaskCompleted = weeksViewModel::toggleTaskFromCalendar,
        onAddTaskForDate = weeksViewModel::addTaskForDate,
        onNavigateToDate = { date -> weeksViewModel.openOrCreateDayForDate(date, onOpenDay) },
        onOpenTask = { openTask = it },
        position = weeksViewModel.calendarPosition,
        weekFooter = { weekStart ->
            val note = data.reflectionFor(weekStart)
            Column {
                goalsData?.let { goals ->
                    WeekGoalsSection(
                        weekId = ArabicCalendarUtils.buildWeekId(LOCAL_USER_ID, weekStart),
                        data = goals,
                        viewModel = goalsViewModel,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (userSettings?.weekAssistantEnabled != false) {
                    TextButton(onClick = { assistantWeekStart = weekStart }) {
                        Text("✨ مساعد الأسبوع")
                    }
                }
                TextButton(onClick = { reflectionWeekStart = weekStart }) {
                    Text(if (note.isBlank()) "أضف تأملات الأسبوع" else "تأملات الأسبوع: $note", maxLines = 2)
                }
            }
        },
        modifier = modifier
    )

    openTask?.let { task ->
        TaskSheetHost(task, dailyViewModel) { openTask = null }
    }

    assistantWeekStart?.let { weekStart ->
        WeekAssistantDialog(
            weekStart = weekStart,
            repository = repository,
            onDismiss = { assistantWeekStart = null }
        )
    }

    reflectionWeekStart?.let { weekStart ->
        var text by remember(weekStart) { mutableStateOf(data.reflectionFor(weekStart)) }
        AlertDialog(
            onDismissRequest = { reflectionWeekStart = null },
            title = { Text("تأملات الأسبوع") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("ما أبرز ما أنجزته وتعلّمته هذا الأسبوع؟") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    weeksViewModel.saveWeekReflection(ArabicCalendarUtils.buildWeekId(LOCAL_USER_ID, weekStart), text)
                    reflectionWeekStart = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { reflectionWeekStart = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun WeeksDashboardData.reflectionFor(weekStart: Date): String {
    val id = ArabicCalendarUtils.buildWeekId(LOCAL_USER_ID, weekStart)
    return reflections[id].orEmpty()
}

@Composable
private fun MoreScreen(onOpen: (NabdaDestination) -> Unit, modifier: Modifier) {
    var showImport by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        val entries = NabdaDestination.entries.filter { it.parent == NabdaDestination.MORE }
        entries.forEachIndexed { index, entry ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        when (entry) {
                            NabdaDestination.IMPORT -> showImport = true
                            // The azkar open over everything, on the ones for this time of day.
                            NabdaDestination.AZKAR -> AzkarNav.open(
                                AzkarKind.forHour(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)).tab()
                            )
                            else -> onOpen(entry)
                        }
                    }
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Icon(entry.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text(entry.titleAr, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (index != entries.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    if (showImport) ImportScheduleDialog(onDismiss = { showImport = false }, onOpen = onOpen)
}

@Composable
private fun ImportScheduleDialog(onDismiss: () -> Unit, onOpen: (NabdaDestination) -> Unit) {
    val weeksViewModel = nabdaViewModel { WeeksDashboardViewModel(it) }
    val isImporting by weeksViewModel.isImportingSchedule.collectAsStateWithLifecycle()
    val importError by weeksViewModel.importError.collectAsStateWithLifecycle()
    ShowMessages(weeksViewModel.statusBannerMessage, weeksViewModel::clearStatusBanner)
    BulkScheduleImportDialog(
        isImporting = isImporting,
        errorMessage = importError,
        onDismiss = {
            weeksViewModel.clearImportError()
            onDismiss()
        },
        onClearError = weeksViewModel::clearImportError,
        onImportJson = { rawJson ->
            weeksViewModel.importBulkScheduleJson(rawJson) { summary ->
                onDismiss()
                // Show the imported schedule right away: the calendar's week of its first day.
                summary.firstImportedDayId?.let(ArabicCalendarUtils::dateFromDayId)?.let { first ->
                    val cal = java.util.Calendar.getInstance().apply { time = first }
                    weeksViewModel.calendarPosition.apply {
                        weekAnchor = first
                        year = cal.get(java.util.Calendar.YEAR)
                        month = cal.get(java.util.Calendar.MONTH)
                        mode = io.github.drahmedabdulrahman10_alt.nabda.ui.components.CalendarGridMode.WEEK
                    }
                    onOpen(NabdaDestination.CALENDAR)
                }
            }
        }
    )
}

/** Asks for the notification permission the first time the app opens (Android 13+). */
@Composable
private fun AskForNotificationPermissionOnce() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("nabda_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("asked_notifications", false)) {
            prefs.edit().putBoolean("asked_notifications", true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** The azkar screen, drawn over everything while it is open. */
@Composable
private fun AzkarOverlay() {
    val tab by AzkarNav.open.collectAsStateWithLifecycle()
    val open = tab ?: return
    AzkarScreen(tab = open, onTab = AzkarNav::open, onClose = { AzkarNav.open.value = null })
}

/** The focus timer screen, drawn over everything while it is open. */
@Composable
private fun FocusOverlay(repository: io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository) {
    val open by FocusTimer.screenOpen.collectAsStateWithLifecycle()
    if (!open) return
    val taskId by FocusTimer.screenTaskId.collectAsStateWithLifecycle()
    val tasks by remember { repository.observeTasks() }.collectAsStateWithLifecycle(initialValue = emptyList())
    FocusScreen(
        task = tasks.firstOrNull { it.id == taskId },
        onClose = { FocusTimer.screenOpen.value = false }
    )
}

/** Shows the focus task picker on shortcut tap, or prompts to add a task when today has none. */
@Composable
private fun FocusPickHost(
    request: Int,
    repository: io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository,
    onOpenToday: () -> Unit,
    onRequestQuickAdd: () -> Unit
) {
    val notifier = LocalNotifier.current
    var open by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(request) {
        if (request > 0) {
            onOpenToday()
            val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
            val hasOpen = repository.observeTasks().first().any { it.dayId == todayId && !it.isCompleted }
            if (hasOpen) {
                open = true
            } else {
                open = false
                notifier.show("مفيش مهام مفتوحة النهارده. أضف مهمة الأول.")
                onRequestQuickAdd()
            }
        }
    }

    if (!open) return
    val tasks by remember { repository.observeTasks() }.collectAsStateWithLifecycle(initialValue = null)
    val loaded = tasks ?: return
    val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
    val openToday = remember(loaded, todayId) {
        loaded
            .filter { it.dayId == todayId && !it.isCompleted }
            .sortedWith(compareBy<DailyTask>({ it.priorityEnum.sortOrder }, { it.sortKey }))
    }
    if (openToday.isEmpty()) {
        LaunchedEffect(Unit) { open = false }
        return
    }
    FocusPickDialog(
        tasks = openToday,
        onPick = { task ->
            FocusTimer.openScreen(task.id)
            open = false
        },
        onDismiss = { open = false }
    )
}
