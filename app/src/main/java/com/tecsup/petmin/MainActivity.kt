package com.tecsup.petmin

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.petmin.data.DayOfWeekMask
import com.tecsup.petmin.data.FeedingCalendarPlanner
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinReminderScheduler
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.ScheduledMeal
import com.tecsup.petmin.data.VisualPortion
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.esp32.UnavailableEsp32Transport
import com.tecsup.petmin.data.ollama.DefaultOllamaChatRepository
import com.tecsup.petmin.data.ollama.OkHttpOllamaChatApi
import com.tecsup.petmin.data.ollama.OllamaConfig
import com.tecsup.petmin.data.ollama.SharedPreferencesQuizQuestionHistory
import com.tecsup.petmin.ui.components.ChallengeAdvanceSelector
import com.tecsup.petmin.ui.components.ChildFriendlyHero
import com.tecsup.petmin.ui.components.DispenserTestPanel
import com.tecsup.petmin.ui.components.DogMood
import com.tecsup.petmin.ui.components.MqttMonitorPanel
import com.tecsup.petmin.ui.components.PetDog
import com.tecsup.petmin.ui.components.PetMinLogo
import com.tecsup.petmin.ui.components.PetMinWelcome
import com.tecsup.petmin.ui.components.VisualPortionPlate
import com.tecsup.petmin.ui.components.VisualPortionSelector
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetCard
import com.tecsup.petmin.ui.theme.PetCyan
import com.tecsup.petmin.ui.theme.PetLemon
import com.tecsup.petmin.ui.theme.PetLilac
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.ui.theme.PetMint
import com.tecsup.petmin.ui.theme.PetPeach
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetSky
import com.tecsup.petmin.ui.theme.PetText
import com.tecsup.petmin.viewmodel.AutomaticFeedingUiState
import com.tecsup.petmin.viewmodel.AutomaticFeedingViewModel
import com.tecsup.petmin.viewmodel.DispenserViewModel
import com.tecsup.petmin.viewmodel.FeedingPlanMealDraft
import com.tecsup.petmin.viewmodel.FeedingPlanMode
import com.tecsup.petmin.viewmodel.FeedingUiState
import com.tecsup.petmin.viewmodel.FeedingViewModel
import com.tecsup.petmin.viewmodel.LearnUiState
import com.tecsup.petmin.viewmodel.LearnViewModel
import com.tecsup.petmin.viewmodel.MqttControlsState
import com.tecsup.petmin.viewmodel.MqttViewModel
import com.tecsup.petmin.viewmodel.PetMinViewModelFactory
import com.tecsup.petmin.viewmodel.PetProfileUiState
import com.tecsup.petmin.viewmodel.PetProfileViewModel
import com.tecsup.petmin.widget.PetMinHomeWidgetProvider

class MainActivity : ComponentActivity() {
    private val missionLaunch = mutableStateOf<MealMissionLaunch?>(null)
    private val widgetLaunch = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        missionLaunch.value = intent.toMealMissionLaunch()
        widgetLaunch.value = intent.getBooleanExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, false)
        enableEdgeToEdge()
        setContent {
            PetMinTheme {
                PetMinWelcome(skip = missionLaunch.value != null || widgetLaunch.value) {
                    com.tecsup.petmin.ui.auth.AuthenticationGate { user, signOut ->
                        PetMinApp(
                            missionLaunch = missionLaunch.value?.takeIf { it.accountUid == user.uid },
                            onMissionConsumed = { missionLaunch.value = null },
                            accountEmail = user.email,
                            onSignOut = signOut,
                            openFeedingFromWidget = widgetLaunch.value,
                            onWidgetConsumed = {
                                widgetLaunch.value = false
                                intent.removeExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        missionLaunch.value = intent.toMealMissionLaunch()
        widgetLaunch.value = intent.getBooleanExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, false)
    }
}

private data class MealMissionLaunch(val scheduleId: Long, val scheduledAtEpochMillis: Long, val accountUid: String?)

private fun android.content.Intent.toMealMissionLaunch(): MealMissionLaunch? {
    if (!hasExtra(PetMinReminderScheduler.EXTRA_MISSION_ID)) return null
    val id = getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
    val at = getLongExtra(PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, -1L)
    return if (id >= 0 && at >= 0) MealMissionLaunch(id, at, getStringExtra(PetMinReminderScheduler.EXTRA_ACCOUNT_UID)) else null
}

private enum class PetTab(val title: String, val icon: ImageVector) {
    Home("Inicio", Icons.Filled.Home),
    Feeding("Comidas", Icons.Filled.Restaurant),
    Learn("Aprender", Icons.Filled.School),
    Game("Juego", Icons.Filled.SportsEsports),
    Profile("Mascota", Icons.Filled.Pets)
}

@Composable
private fun PetMinApp(
    accountEmail: String,
    onSignOut: () -> Unit,
    missionLaunch: MealMissionLaunch? = null,
    onMissionConsumed: () -> Unit = {},
    openFeedingFromWidget: Boolean = false,
    onWidgetConsumed: () -> Unit = {}
) {
    var selected by rememberSaveable { mutableStateOf(PetTab.Home) }
    var showDispenserConfig by rememberSaveable { mutableStateOf(false) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var dueChallengeMeal by remember { mutableStateOf<ScheduledMeal?>(null) }
    BackHandler(enabled = showDispenserConfig) { showDispenserConfig = false }
    BackHandler(enabled = selected != PetTab.Home && !showDispenserConfig) { selected = PetTab.Home }
    val context = LocalContext.current.applicationContext
    val mqttMonitor: MqttViewModel = viewModel(factory = MqttViewModel.factory(context))
    val repository = remember {
        val database = PetMinDatabase.getInstance(context)
        PetMinRepository(database.petProfileDao(), database.feedingScheduleDao())
    }
    val automaticFeeding: AutomaticFeedingViewModel = viewModel(factory = remember(repository, mqttMonitor) {
        AutomaticFeedingViewModel.factory(repository.observeFeedingSchedules(), mqttMonitor.repository)
    })
    val automaticState by automaticFeeding.state.collectAsStateWithLifecycle()
    val deviceState by mqttMonitor.state.collectAsStateWithLifecycle()
    val feedingMissionRepository = remember { FeedingMissionRepository(PetMinDatabase.getInstance(context).feedingOccurrenceDao()) }
    val reminderScheduler = remember { PetMinReminderScheduler(context) }
    var ollamaBaseUrl by remember { mutableStateOf(OllamaConfig.baseUrl(context)) }
    val learnStore = remember(context) {
        com.tecsup.petmin.data.learn.LearnStoreRepository(
            baseUrl = { com.tecsup.petmin.data.learn.LearnStoreConfig.baseUrl(context) }
        )
    }
    val learnRepository = remember(context) {
        DefaultOllamaChatRepository(
            OkHttpOllamaChatApi(
                baseUrl = ollamaBaseUrl,
                model = OllamaConfig.model,
                baseUrlProvider = { OllamaConfig.baseUrl(context) }
            ),
            questionHistory = SharedPreferencesQuizQuestionHistory(
                context.getSharedPreferences("petmin_education", android.content.Context.MODE_PRIVATE)
            ),
            purchasedQuiz = { learnStore.questions() },
            purchasedQuizFor = learnStore::questions,
            purchasedAnswer = learnStore::recordAnswer
        )
    }
    val dispenserConfigRepository = remember { DispenserConfigRepository(PetMinDatabase.getInstance(context).dispenserConfigDao()) }
    val dispenserConnectionRepository = remember { Esp32ConnectionRepository(UnavailableEsp32Transport()) }
    val mealServoRepository = remember(mqttMonitor) {
        val db = PetMinDatabase.getInstance(context)
        val localClaims = com.tecsup.petmin.data.AndroidFreeQuizOpeningClaims(context)
        com.tecsup.petmin.data.MealServoRepository(
            db.mealServoDao(),
            db.feedingOccurrenceDao(),
            db.feedingScheduleDao(),
            mqttMonitor.repository,
            freeQuizClaims = com.tecsup.petmin.data.FreeQuizOpeningClaims { id -> learnStore.claimFreeOpening(id) && localClaims.claim(id) }
        )
    }
    val factory = remember(repository, feedingMissionRepository, reminderScheduler, learnRepository, dispenserConfigRepository, dispenserConnectionRepository) {
        PetMinViewModelFactory(repository, feedingMissionRepository, reminderScheduler, learnRepository, dispenserConfigRepository, dispenserConnectionRepository, mealServoRepository)
    }
    val profileViewModel: PetProfileViewModel = viewModel(factory = factory)
    val feedingViewModel: FeedingViewModel = viewModel(factory = factory)
    val learnViewModel: LearnViewModel = viewModel(factory = factory)
    val dispenserViewModel: DispenserViewModel = viewModel(factory = factory)
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val feedingState by feedingViewModel.uiState.collectAsStateWithLifecycle()
    val learnState by learnViewModel.uiState.collectAsStateWithLifecycle()
    val accountControls by mqttMonitor.controls.collectAsStateWithLifecycle()

    if (showAccount) {
        AlertDialog(
            onDismissRequest = { showAccount = false },
            title = { Text("Cuenta de la familia") },
            text = { Text("$accountEmail\n\nLos perfiles y horarios de esta cuenta se guardan en este teléfono. Al cerrar sesión se ocultarán tus datos y se pausarán sus avisos locales. La programación ya confirmada en el ESP32 permanece en la placa.") },
            confirmButton = {
                TextButton(
                    onClick = { showAccount = false; onSignOut() },
                    enabled = !learnState.missionSaving && !learnState.servoInProgress && !accountControls.busy
                ) { Text("Cerrar sesión") }
            },
            dismissButton = { TextButton(onClick = { showAccount = false }) { Text("Volver") } }
        )
    }

    LaunchedEffect(selected) {
        if (selected == PetTab.Game && learnViewModel.uiState.value.mission == null) learnViewModel.prepareQuiz()
    }
    LaunchedEffect(feedingState.schedules) {
        feedingViewModel.rescheduleReminders()
        PetMinHomeWidgetProvider.requestUpdate(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) feedingViewModel.rescheduleReminders()
        else feedingViewModel.notificationPermissionDenied()
    }
    LaunchedEffect(openFeedingFromWidget) {
        if (openFeedingFromWidget) {
            selected = PetTab.Feeding
            showDispenserConfig = false
            feedingViewModel.showCurrentMonth()
            onWidgetConsumed()
        }
    }
    LaunchedEffect(missionLaunch) {
        missionLaunch?.let { requested ->
            val meal = feedingViewModel.challengeFor(requested.scheduleId, requested.scheduledAtEpochMillis)
            showDispenserConfig = false
            if (meal != null) {
                selected = PetTab.Game
                learnViewModel.startMission(
                    meal.schedule.id,
                    meal.scheduledAtEpochMillis,
                    meal.schedule.amountGrams,
                    meal.schedule.portionLevel,
                    meal.schedule.notificationLeadMinutes
                )
            } else {
                selected = PetTab.Feeding
                feedingViewModel.selectCalendarDate(FeedingCalendarPlanner.localDateEpochDay(requested.scheduledAtEpochMillis))
            }
            dueChallengeMeal = feedingViewModel.dueMeal()
            onMissionConsumed()
        }
    }
    val missionLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(feedingViewModel, missionLifecycle) {
        missionLifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                dueChallengeMeal = feedingViewModel.dueMeal()
                kotlinx.coroutines.delay(1_000)
            }
        }
    }

    Scaffold(
        containerColor = PetBackground,
        topBar = {
            if (selected != PetTab.Learn || showDispenserConfig) {
                PetMinBrand(onOpenDispenserConfig = { showDispenserConfig = true }, onOpenAccount = { showAccount = true })
            }
        },
        floatingActionButton = {
            val meal = dueChallengeMeal
            if (meal != null && !showDispenserConfig && selected != PetTab.Game) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val occurrenceId = com.tecsup.petmin.data.FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis)
                        val currentMission = learnViewModel.uiState.value.mission
                        selected = PetTab.Game
                        showDispenserConfig = false
                        if (currentMission?.occurrenceId != occurrenceId || currentMission.missionStatus == "COMPLETED") {
                            learnViewModel.startMission(
                                meal.schedule.id,
                                meal.scheduledAtEpochMillis,
                                meal.schedule.amountGrams,
                                meal.schedule.portionLevel,
                                meal.schedule.notificationLeadMinutes
                            )
                        }
                    },
                    icon = { Icon(Icons.Filled.SportsEsports, contentDescription = null) },
                    text = { Text("¡Reto listo!", fontWeight = FontWeight.Bold) },
                    containerColor = PetLemon,
                    contentColor = PetText,
                    modifier = Modifier.testTag("dueChallengeFab")
                )
            }
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PetBorder),
                shadowElevation = 8.dp
            ) {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    PetTab.values().forEach { tab ->
                        val isSelected = selected == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                selected = tab
                                showDispenserConfig = false
                            },
                            modifier = Modifier.testTag("tab${tab.name}"),
                            icon = {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) PetSky else Color.Transparent
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = null,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).size(22.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    tab.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PetBlue,
                                selectedTextColor = PetBlue,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = PetSecondaryText,
                                unselectedTextColor = PetSecondaryText
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        ScreenContent(
            tab = selected,
            automaticState = automaticState,
            onSyncAutomatic = automaticFeeding::requestSync,
            lastAutoAt = deviceState.lastAutoAt,
            lastAutoStatus = deviceState.lastAutoStatus,
            modifier = Modifier.fillMaxSize().padding(padding),
            onNavigate = { selected = it; showDispenserConfig = false },
            showDispenserConfig = showDispenserConfig,
            onCloseDispenserConfig = { showDispenserConfig = false },
            profileState = profileState,
            feedingState = feedingState,
            profileViewModel = profileViewModel,
            feedingViewModel = feedingViewModel,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    runCatching { context.startActivity(com.tecsup.petmin.data.FeedingNotificationAccess.notificationSettings(context)) }
                        .onFailure { feedingViewModel.rescheduleReminders() }
                }
            },
            learnState = learnState,
            learnViewModel = learnViewModel,
            dispenserViewModel = dispenserViewModel,
            mqttMonitor = mqttMonitor,
            ollamaBaseUrl = ollamaBaseUrl,
            onSaveOllamaBaseUrl = { value ->
                try {
                    OllamaConfig.saveBaseUrl(context, value)
                    ollamaBaseUrl = OllamaConfig.baseUrl(context)
                    null
                } catch (exception: IllegalArgumentException) {
                    exception.message ?: "La dirección del servidor no es válida."
                }
            }
        )
    }
}

@Composable
private fun PetMinBrand(onOpenDispenserConfig: () -> Unit, onOpenAccount: () -> Unit) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Column(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(top = 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = PetSky,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(42.dp)
                ) {
                    IconButton(onClick = onOpenAccount, modifier = Modifier.testTag("accountSettings")) {
                        Icon(Icons.Filled.Person, contentDescription = "Cuenta de la familia", tint = PetBlue)
                    }
                }
                PetMinLogo(Modifier.align(Alignment.Center).size(width = 188.dp, height = 56.dp), horizontal = true)
                Surface(
                    shape = CircleShape,
                    color = PetSky,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(42.dp)
                ) {
                    IconButton(onClick = onOpenDispenserConfig, modifier = Modifier.testTag("dispenserSettings")) {
                        Icon(Icons.Filled.Settings, contentDescription = "Configuración del dispensador", tint = PetBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun MascotHeroCard(
    title: String,
    description: String,
    tint: Color,
    mood: DogMood = DogMood.Happy
) {
    ChildFriendlyHero(title, description, tint, mood)
}

@Composable
private fun ScreenContent(
    tab: PetTab,
    automaticState: AutomaticFeedingUiState,
    onSyncAutomatic: () -> Unit,
    lastAutoAt: Long?,
    lastAutoStatus: String?,
    modifier: Modifier = Modifier,
    onNavigate: (PetTab) -> Unit,
    showDispenserConfig: Boolean,
    onCloseDispenserConfig: () -> Unit,
    profileState: PetProfileUiState,
    feedingState: FeedingUiState,
    profileViewModel: PetProfileViewModel,
    feedingViewModel: FeedingViewModel,
    onRequestNotifications: () -> Unit,
    learnState: LearnUiState,
    learnViewModel: LearnViewModel,
    dispenserViewModel: DispenserViewModel,
    mqttMonitor: MqttViewModel,
    ollamaBaseUrl: String,
    onSaveOllamaBaseUrl: (String) -> String?,
) {
    val screenScrollState = rememberScrollState()
    LaunchedEffect(tab, showDispenserConfig) { screenScrollState.scrollTo(0) }
    LaunchedEffect(tab, showDispenserConfig, learnState.quizQuestionIndex, learnState.quizQuestions) {
        if (tab == PetTab.Game && !showDispenserConfig) screenScrollState.scrollTo(0)
    }
    if (!showDispenserConfig && tab == PetTab.Learn) {
        LearnScreen(
            modifier = modifier.padding(horizontal = 12.dp),
            state = learnState,
            baseUrl = ollamaBaseUrl,
            onSaveBaseUrl = onSaveOllamaBaseUrl,
            onGoHome = { onNavigate(PetTab.Home) },
            onQuestionChange = learnViewModel::updateQuestion,
            onSendQuestion = learnViewModel::sendQuestion,
            onRetry = learnViewModel::retryLastQuestion
        )
        return
    }
    Column(
        modifier.fillMaxSize()
            .verticalScroll(screenScrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        if (showDispenserConfig) {
            DispenserConfigurationScreen(
                mqttMonitor = mqttMonitor,
                mealBusy = learnState.missionSaving || learnState.servoInProgress,
                onTestOpen = { portionLevel ->
                    val current = learnViewModel.uiState.value
                    mqttMonitor.openDispenserForTest(
                        authorizedByAdult = true,
                        mealBusy = current.missionSaving || current.servoInProgress,
                        portionLevel = portionLevel
                    )
                },
                onBack = onCloseDispenserConfig
            )
        } else when (tab) {
            PetTab.Home -> HomeScreen(onNavigate, feedingState)
            PetTab.Feeding -> FeedingScreen(
                state = feedingState,
                automaticState = automaticState,
                onSyncAutomatic = onSyncAutomatic,
                lastAutoAt = lastAutoAt,
                lastAutoStatus = lastAutoStatus,
                onSelectDate = feedingViewModel::selectCalendarDate,
                onMoveMonth = feedingViewModel::moveCalendarMonth,
                onToday = feedingViewModel::showCurrentMonth,
                onNewSchedule = feedingViewModel::beginMealPlan,
                onDraftDate = feedingViewModel::updateDraftDate,
                onEndDate = feedingViewModel::updateEndDate,
                onOneTimeChange = feedingViewModel::updateOneTime,
                onDraftActiveChange = feedingViewModel::updateDraftActive,
                onNameChange = feedingViewModel::updateName,
                onTimeChange = feedingViewModel::updateTime,
                onAmountChange = feedingViewModel::updateAmount,
                onPortionChange = feedingViewModel::updatePortion,
                onAdvanceChange = feedingViewModel::updateChallengeAdvance,
                onWeekdayToggle = feedingViewModel::toggleWeekday,
                onSave = feedingViewModel::saveSchedule,
                onEdit = feedingViewModel::beginEditing,
                onDelete = feedingViewModel::deleteSchedule,
                onActiveChange = feedingViewModel::setScheduleActive,
                onRequestNotifications = onRequestNotifications,
                onRefreshReminders = feedingViewModel::rescheduleReminders,
                onRetryLoad = feedingViewModel::retryLoading,
                onCancel = feedingViewModel::cancelEditing,
                onPlanCount = feedingViewModel::chooseMealCount,
                onPlanCustomize = feedingViewModel::customizeMealPlan,
                onPlanAddExisting = feedingViewModel::addMealToExistingPlan,
                onPlanEdit = feedingViewModel::editMealPlan,
                onPlanAddMeal = feedingViewModel::addMealToPlan,
                onPlanRemoveMeal = feedingViewModel::removePlanMeal,
                onPlanMealChange = feedingViewModel::updatePlanMeal,
                onPlanSave = feedingViewModel::saveMealPlan,
                onPlanClose = feedingViewModel::closeMealPlan
            )
            PetTab.Learn -> Unit
            PetTab.Game -> {
                LearningGameScreen(
                    state = learnState,
                    history = feedingState.missionHistory,
                    testInProgress = mqttMonitor.controls.collectAsStateWithLifecycle<MqttControlsState>().value.testInProgress,
                    onBack = { onNavigate(PetTab.Learn) },
                    onNewQuiz = learnViewModel::startRandomQuiz,
                    onQuizSelect = { answer -> if (!mqttMonitor.controls.value.testInProgress) learnViewModel.selectQuizAnswer(answer) },
                    onQuizRetry = learnViewModel::retryQuizAnswer,
                    onQuizRestart = learnViewModel::retryQuizPreparation,
                    onQuizRetrySave = { if (!mqttMonitor.controls.value.testInProgress) learnViewModel.retryMissionSave() },
                    onCheckMealOpening = { if (!mqttMonitor.controls.value.testInProgress) learnViewModel.checkCompletedMealOpening() },
                    onFreeQuizPortionChange = learnViewModel::selectFreeQuizPortion,
                    onCheckFreeOpening = { if (!mqttMonitor.controls.value.testInProgress) learnViewModel.checkFreeQuizOpening() }
                )
            }
            PetTab.Profile -> ProfileScreen(
                state = profileState,
                learnState = learnState,
                onNameChange = profileViewModel::updateName,
                onSpeciesChange = profileViewModel::updateSpecies,
                onAgeChange = profileViewModel::updateAge,
                onSave = profileViewModel::saveProfile,
                onDelete = profileViewModel::deleteProfile,
                onRetryLoad = profileViewModel::retryLoading
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HomeScreen(onNavigate: (PetTab) -> Unit, feedingState: FeedingUiState) {
    MascotHeroCard("¡Hola, cuidador!", "Aprendamos a cuidar a tu mascota, paso a paso.", PetSky)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickLinkCard(Modifier.weight(1f).testTag("homeLearn"), "Aprender", R.drawable.pet_books, PetLemon) { onNavigate(PetTab.Learn) }
        QuickLinkCard(Modifier.weight(1f).testTag("homeGame"), "Juego", R.drawable.pet_play_toy, PetLilac) { onNavigate(PetTab.Game) }
    }

    val now = System.currentTimeMillis()
    val nextMeal = feedingState.schedules.filter { it.isActive }.mapNotNull { schedule ->
        runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull()
    }.minByOrNull { it.second.scheduledAtEpochMillis }

    ContentCard(
        modifier = Modifier.clickable { onNavigate(PetTab.Feeding) }.testTag("homeNextMeal"),
        containerColor = PetMint
    ) {
        if (feedingState.isLoading || feedingState.loadErrorMessage != null) {
            Text(
                if (feedingState.isLoading) "Cargando los horarios…" else "No se pudieron consultar los horarios.",
                style = MaterialTheme.typography.bodyLarge,
                color = PetText
            )
        } else if (nextMeal == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, tint = PetBlue, modifier = Modifier.size(24.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Próxima comida", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = Color.White) {
                            Text(
                                "Sin horario",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetSecondaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("Aún sin horario. Pide ayuda a un adulto.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
            }
        } else {
            val (schedule, occurrence) = nextMeal
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = PetBlue, modifier = Modifier.size(24.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Próxima comida", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = Color.White) {
                            Text(
                                "Activa",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(schedule.name, style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.ExtraBold)
                    Text(
                        java.text.SimpleDateFormat("EEE d MMM · HH:mm", java.util.Locale.forLanguageTag("es-PE"))
                            .format(java.util.Date(occurrence.scheduledAtEpochMillis))
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PetText
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Ver comidas", tint = PetBlue)
            }
        }
    }

    SectionHeading("Misiones en familia")
    Text("Elige una idea para hoy.", style = MaterialTheme.typography.bodyLarge, color = PetSecondaryText)
    HomeMissionList()

    SectionHeading("¿Qué hacemos hoy?")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickLinkCard(
            modifier = Modifier.weight(1f),
            title = "Comidas",
            illustration = R.drawable.pet_food_bowl,
            color = PetMint,
            onClick = { onNavigate(PetTab.Feeding) }
        )
        QuickLinkCard(
            modifier = Modifier.weight(1f),
            title = "Mi mascota",
            illustration = R.drawable.pet_clipboard,
            color = PetLilac,
            onClick = { onNavigate(PetTab.Profile) }
        )
    }
}

@Composable
private fun HomeMissionList() {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeMissionCard(R.drawable.pet_water_bowl, "Agua fresca", "Revisa su cuenco con una persona adulta.", "Hoy", PetSky)
        HomeMissionCard(R.drawable.pet_play_toy, "Jugar juntos", "Elijan un juego seguro para los dos.", "En familia", PetMint)
        HomeMissionCard(R.drawable.pet_clipboard, "Un rincón limpio", "Revisen juntos que esté limpio y cómodo.", "Cuidado", PetLilac)
    }
}

@Composable
private fun HomeMissionCard(illustration: Int, title: String, description: String, badge: String, tint: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painterResource(illustration),
                contentDescription = null,
                modifier = Modifier
                    .size(width = 72.dp, height = 68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tint)
                    .padding(6.dp),
                contentScale = ContentScale.Fit
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    Surface(shape = CircleShape, color = tint) {
                        Text(
                            badge,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(description, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    }
}

@Composable
private fun QuickLinkCard(
    modifier: Modifier = Modifier,
    title: String,
    illustration: Int,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.heightIn(min = 156.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.72f)) {
                Image(
                    painterResource(illustration),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(width = 72.dp, height = 60.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir $title", tint = PetBlue, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FeedingScreen(
    state: FeedingUiState,
    automaticState: AutomaticFeedingUiState,
    onSyncAutomatic: () -> Unit,
    lastAutoAt: Long?,
    lastAutoStatus: String?,
    onSelectDate: (Long) -> Unit,
    onMoveMonth: (Int) -> Unit,
    onToday: () -> Unit,
    onNewSchedule: () -> Unit,
    onDraftDate: (Long) -> Unit,
    onEndDate: (Long?) -> Unit,
    onOneTimeChange: (Boolean) -> Unit,
    onDraftActiveChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onPortionChange: (Int) -> Unit,
    onAdvanceChange: (Int) -> Unit,
    onWeekdayToggle: (Int) -> Unit,
    onSave: () -> Unit,
    onEdit: (FeedingScheduleEntity) -> Unit,
    onDelete: (FeedingScheduleEntity) -> Unit,
    onActiveChange: (FeedingScheduleEntity, Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onRetryLoad: () -> Unit,
    onRefreshReminders: () -> Unit,
    onCancel: () -> Unit,
    onPlanCount: (Int) -> Unit,
    onPlanCustomize: () -> Unit,
    onPlanAddExisting: () -> Unit,
    onPlanEdit: () -> Unit,
    onPlanAddMeal: () -> Unit,
    onPlanRemoveMeal: (Long) -> Unit,
    onPlanMealChange: (Long, FeedingPlanMealDraft.() -> FeedingPlanMealDraft) -> Unit,
    onPlanSave: () -> Unit,
    onPlanClose: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<FeedingScheduleEntity?>(null) }
    var showAdultControls by rememberSaveable { mutableStateOf(false) }
    var showDispenserDetails by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    MascotHeroCard(
        "Rutinas con cariño",
        "El reto abre antes de comer. Juega con tu familia: la comida conserva su propio horario.",
        PetMint,
        DogMood.Neutral
    )

    ContentCard(containerColor = if (automaticState.confirmed) PetMint else PetPeach) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Programación del dispensador", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.clickable { showDispenserDetails = !showDispenserDetails }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (showDispenserDetails) "Ocultar" else "Detalles",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        if (showDispenserDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = PetBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            if (automaticState.confirmed) "Revisa la confirmación del plan y la compatibilidad del ESP32 con apertura por reto."
            else "Pide a un adulto que revise la confirmación de los horarios en los ajustes.",
            style = MaterialTheme.typography.bodyMedium,
            color = PetText
        )
        if (showDispenserDetails || showAdultControls) {
            Text(automaticState.message, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            if (automaticState.canSync) Button(onClick = onSyncAutomatic) { Text("Confirmar y sincronizar horarios") }
        }
        if ((showDispenserDetails || showAdultControls) && lastAutoAt != null) {
            val at = java.text.SimpleDateFormat("dd/MM HH:mm", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(java.util.Date(lastAutoAt * 1000))
            Text(
                "Último intento programado ($at): " + when (lastAutoStatus) {
                    "applied" -> "el dispositivo confirmó la orden; revisa el plato, no se midió alimento."
                    "skipped" -> "el ESP32 informó que no aplicó la apertura."
                    else -> "resultado no confirmado."
                },
                style = MaterialTheme.typography.bodySmall,
                color = PetSecondaryText
            )
        }
    }
    (state.loadErrorMessage ?: state.historyErrorMessage)?.let { message ->
        FeedbackText(message, isError = true)
        OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth()) { Text("Reintentar carga") }
    }
    SectionHeading("Calendario de comidas")
    FeedingMonthlyCalendar(
        schedules = state.schedules,
        monthEpochDay = state.displayedMonthEpochDay,
        selectedEpochDay = state.selectedDateEpochDay,
        onSelectDate = onSelectDate,
        onMoveMonth = onMoveMonth,
        onToday = onToday
    )
    val dailyMeals = FeedingCalendarPlanner.mealsForDate(state.schedules, state.selectedDateEpochDay)
    val dailySummary = FeedingCalendarPlanner.dailySummary(dailyMeals)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            FeedingCalendarPlanner.formatDate(state.selectedDateEpochDay).replaceFirstChar { it.uppercase() },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            color = PetText,
            fontWeight = FontWeight.Bold
        )
        Text("${dailyMeals.size} comidas", style = MaterialTheme.typography.labelLarge, color = PetSecondaryText)
    }
    if (!state.isLoading && state.loadErrorMessage == null) ContentCard(containerColor = PetSky) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${dailySummary.mealCount} comidas programadas", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.Bold)
                Text("Rutinas activas para este día", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
            Text(
                if (dailySummary.hasVisualPortions) "A ojo" else "${dailySummary.activeScheduledGrams} g",
                style = MaterialTheme.typography.titleLarge,
                color = PetBlue,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text("Total programado; no indica alimento dispensado.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
    }
    OutlinedButton(
        onClick = { showAdultControls = !showAdultControls },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text(if (showAdultControls) "Cerrar ajustes para adultos" else "Ajustes para adultos", fontWeight = FontWeight.Bold)
    }
    if (showAdultControls) {
        ContentCard(containerColor = PetSky) {
            Text("Programación de comidas", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Text("Una persona adulta puede elegir horarios y porciones. Consulta con un veterinario para definir la cantidad adecuada.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            Button(
                onClick = onNewSchedule,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("newFeedingFab"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Programar comida", fontWeight = FontWeight.Bold)
            }
            com.tecsup.petmin.ui.components.FeedingNotificationSettings(onRequestNotifications, onRefresh = onRefreshReminders)
        }
    }
    if (state.isLoading) CircularProgressIndicator(color = PetBlue)
    if (dailyMeals.isEmpty() && !state.isLoading && state.loadErrorMessage == null) {
        ContentCard(containerColor = PetSky) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PetDog(Modifier.size(width = 72.dp, height = 82.dp), DogMood.Neutral)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Día tranquilo", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    Text("No hay comidas programadas para esta fecha.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
            }
        }
    } else {
        dailyMeals.forEach { meal ->
            CalendarMealCard(
                meal = meal,
                mission = state.missionHistory.firstOrNull { it.occurrenceId == com.tecsup.petmin.data.FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis) },
                showAdultControls = showAdultControls,
                onEdit = { onSelectDate(state.selectedDateEpochDay); onEdit(meal.schedule) },
                onDelete = { pendingDelete = meal.schedule },
                onActiveChange = { enabled -> onActiveChange(meal.schedule, enabled) }
            )
        }
    }
    state.errorMessage?.let { FeedbackText(it, isError = true) }
    state.noticeMessage?.let { FeedbackText(it) }

    if (state.isPlanOpen) {
        FeedingPlanBottomSheet(
            state = state,
            onCount = onPlanCount,
            onCustomize = onPlanCustomize,
            onAddExisting = onPlanAddExisting,
            onEditPlan = onPlanEdit,
            onAddMeal = onPlanAddMeal,
            onRemoveMeal = onPlanRemoveMeal,
            onMealChange = onPlanMealChange,
            onSave = onPlanSave,
            onClose = onPlanClose,
            context = context
        )
    } else if (state.isFormOpen) {
        FeedingScheduleBottomSheet(
            state = state,
            onNameChange = onNameChange,
            onTimeChange = onTimeChange,
            onAmountChange = onAmountChange,
            onPortionChange = onPortionChange,
            onAdvanceChange = onAdvanceChange,
            onWeekdayToggle = onWeekdayToggle,
            onDraftDate = onDraftDate,
            onEndDate = onEndDate,
            onOneTimeChange = onOneTimeChange,
            onDraftActiveChange = onDraftActiveChange,
            onSave = onSave,
            onCancel = { onCancel() },
            context = context
        )
    }

    pendingDelete?.let { schedule ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar horario") },
            text = { Text("¿Quieres eliminar el horario de ${formatTime(schedule.timeMinutes)}?") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(schedule)
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FeedingMonthlyCalendar(
    schedules: List<FeedingScheduleEntity>,
    monthEpochDay: Long,
    selectedEpochDay: Long,
    onSelectDate: (Long) -> Unit,
    onMoveMonth: (Int) -> Unit,
    onToday: () -> Unit
) {
    val monthDate = java.util.Date(monthEpochDay * 86_400_000L)
    val monthLabel = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.forLanguageTag("es-PE"))
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        .format(monthDate)
        .replaceFirstChar { it.uppercase() }
    val today = FeedingCalendarPlanner.today()
    ContentCard(containerColor = Color.White) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMoveMonth(-1) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior") }
            Text(monthLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            TextButton(onClick = onToday) { Text("Hoy", color = PetBlue, fontWeight = FontWeight.Bold) }
            IconButton(onClick = { onMoveMonth(1) }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente") }
        }
        val weekdayLabels = listOf("L", "M", "X", "J", "V", "S", "D")
        Row(Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = PetSecondaryText, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        val days = FeedingCalendarPlanner.monthGrid(monthEpochDay)
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val meals = FeedingCalendarPlanner.mealsForDate(schedules, cell.epochDay)
                    val selected = cell.epochDay == selectedEpochDay
                    val spokenDate = "${FeedingCalendarPlanner.formatDate(cell.epochDay)}, ${meals.size} comidas"
                    Column(
                        Modifier.weight(1f).height(54.dp).clickable { onSelectDate(cell.epochDay) }.semantics { contentDescription = spokenDate; this.selected = selected }.padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = CircleShape,
                            color = if (selected) PetBlue else Color.Transparent,
                            border = if (cell.epochDay == today && !selected) BorderStroke(1.dp, PetBlue) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    FeedingCalendarPlanner.dateParts(cell.epochDay).day.toString(),
                                    color = when {
                                        selected -> Color.White
                                        !cell.belongsToMonth -> PetSecondaryText
                                        else -> PetText
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected || cell.epochDay == today) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        Box(
                            Modifier.size(5.dp).background(
                                when {
                                    meals.any { it.schedule.isActive } -> PetCyan
                                    meals.isNotEmpty() -> PetBorder
                                    else -> Color.Transparent
                                },
                                CircleShape
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMealCard(
    meal: ScheduledMeal,
    mission: com.tecsup.petmin.data.FeedingOccurrenceEntity?,
    showAdultControls: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActiveChange: (Boolean) -> Unit
) {
    val schedule = meal.schedule
    ContentCard(containerColor = if (schedule.isActive) PetMint else PetSky) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(5.dp).height(94.dp).background(if (schedule.isActive) PetBlue else PetBorder, RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatTime(schedule.timeMinutes), style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.ExtraBold)
                Text(schedule.name, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(
                    "${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)} · ${if (schedule.isOneTime) "Comida única" else "Cada " + formatWeekdays(schedule.daysOfWeekMask)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
                Text(
                    when {
                        !schedule.isActive -> "Pausada"
                        mission?.missionStatus == "COMPLETED" -> "Activa"
                        else -> "Activa · pendiente"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (schedule.isActive) PetBlue else PetSecondaryText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when (mission?.missionStatus) {
                        "COMPLETED" -> "Misión educativa completada · ${mission.pointsAwarded} puntos"
                        "IN_PROGRESS" -> "Misión educativa en progreso"
                        else -> "Misión educativa disponible"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
            if (schedule.portionLevel != null) {
                VisualPortionPlate(schedule.portionLevel, Modifier.size(64.dp))
            } else {
                Image(painterResource(R.drawable.pet_food_bowl), contentDescription = null, modifier = Modifier.size(56.dp), contentScale = ContentScale.Fit)
            }
        }
        if (showAdultControls) Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${if (schedule.isActive) "Activa" else "Pausada"} · reto ${schedule.notificationLeadMinutes} min antes", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = PetSecondaryText)
                Switch(checked = schedule.isActive, onCheckedChange = onActiveChange)
            }
            Row {
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onDelete) { Text("Eliminar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedingScheduleBottomSheet(
    state: FeedingUiState,
    onNameChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onPortionChange: (Int) -> Unit,
    onAdvanceChange: (Int) -> Unit,
    onWeekdayToggle: (Int) -> Unit,
    onDraftDate: (Long) -> Unit,
    onEndDate: (Long?) -> Unit,
    onOneTimeChange: (Boolean) -> Unit,
    onDraftActiveChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    context: android.content.Context
) {
    var showEndDate by remember(state.editingId, state.endDateEpochDay) { mutableStateOf(state.endDateEpochDay != null) }
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PetBackground
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 820.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("PROGRAMACIÓN", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text(if (state.editingId == null) "Nueva comida" else "Editar comida", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
                }
                PetDog(Modifier.size(width = 62.dp, height = 68.dp), DogMood.Happy)
            }
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre de la comida") },
                placeholder = { Text("Desayuno, almuerzo, cena…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.isOneTime, onClick = { onOneTimeChange(true) }, label = { Text("Una sola vez") })
                FilterChip(selected = !state.isOneTime, onClick = { onOneTimeChange(false) }, label = { Text("Cada semana") })
            }
            OutlinedButton(
                onClick = {
                    val parts = FeedingCalendarPlanner.dateParts(state.draftDateEpochDay)
                    android.app.DatePickerDialog(context, { _, year, month, day -> onDraftDate(FeedingCalendarPlanner.dateEpochDay(year, month, day)) }, parts.year, parts.month, parts.day).show()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Fecha ${if (state.isOneTime) "de la comida" else "de inicio"}: ${FeedingCalendarPlanner.formatDate(state.draftDateEpochDay)}")
            }
            Text("Hora programada", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = {
                    val parts = state.time.split(":")
                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
                    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    android.app.TimePickerDialog(context, { _, h, m -> onTimeChange("%02d:%02d".format(h, m)) }, hour, minute, true).show()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (state.time.isBlank()) "Seleccionar hora · 24 horas" else state.time)
            }
            if (!state.isOneTime) {
                Text("Se repite en", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
                WeekdaySelector(state.selectedWeekdays, onWeekdayToggle)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Definir fecha de finalización", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Switch(checked = showEndDate, onCheckedChange = { enabled -> showEndDate = enabled; onEndDate(if (enabled) state.draftDateEpochDay else null) })
                }
                if (showEndDate) OutlinedButton(
                    onClick = {
                        val parts = FeedingCalendarPlanner.dateParts(state.endDateEpochDay ?: state.draftDateEpochDay)
                        android.app.DatePickerDialog(context, { _, year, month, day -> onEndDate(FeedingCalendarPlanner.dateEpochDay(year, month, day)) }, parts.year, parts.month, parts.day).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Finaliza: ${FeedingCalendarPlanner.formatDate(state.endDateEpochDay ?: state.draftDateEpochDay)}")
                }
            }
            VisualPortionSelector(state.portionLevel, onPortionChange, title = "Porción de esta comida")
            if (state.portionLevel == null && state.amountGrams.isNotBlank()) Text("Registro anterior: ${state.amountGrams} g. Elige una porción para cambiarlo a cantidad visual.", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (state.draftIsActive) "Rutina activa" else "Rutina pausada", style = MaterialTheme.typography.bodyMedium, color = PetText)
                Switch(checked = state.draftIsActive, onCheckedChange = onDraftActiveChange)
            }
            ChallengeAdvanceSelector(state.notificationLeadMinutes, onAdvanceChange)
            Text("Pídele ayuda a una persona adulta para elegir los horarios y la cantidad. La misión es opcional.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            state.errorMessage?.let { FeedbackText(it, isError = true) }
            state.noticeMessage?.let { FeedbackText(it) }
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) {
                Text(if (state.isSaving) "Guardando…" else if (state.editingId == null) "Guardar comida" else "Guardar cambios")
            }
            OutlinedButton(onClick = onCancel, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cancelar") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedingPlanBottomSheet(
    state: FeedingUiState,
    onCount: (Int) -> Unit,
    onCustomize: () -> Unit,
    onAddExisting: () -> Unit,
    onEditPlan: () -> Unit,
    onAddMeal: () -> Unit,
    onRemoveMeal: (Long) -> Unit,
    onMealChange: (Long, FeedingPlanMealDraft.() -> FeedingPlanMealDraft) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    context: android.content.Context
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PetBackground
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 920.dp).verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("ALIMENTACIÓN", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text("Plan de alimentación", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                    Text("Organiza las comidas de tu mascota.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
                PetDog(Modifier.size(width = 64.dp, height = 70.dp), DogMood.Happy)
            }

            when (state.planMode) {
                FeedingPlanMode.CHOOSE_COUNT -> {
                    ContentCard(containerColor = Color.White) {
                        Text("¿Cuántas comidas quieres programar al día?", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        Text("Puedes añadir o quitar comidas después. Esta elección no es una recomendación veterinaria.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { onCount(2) }, modifier = Modifier.weight(1f).heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp)) { Text("2 comidas") }
                            OutlinedButton(onClick = { onCount(3) }, modifier = Modifier.weight(1f).heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp)) { Text("3 comidas") }
                        }
                        Button(onClick = onCustomize, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Personalizar") }
                    }
                }
                FeedingPlanMode.EXISTING -> {
                    ContentCard(containerColor = Color.White) {
                        Text("Tu plan actual", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        state.schedules.sortedBy { it.timeMinutes }.forEach { schedule ->
                            Text(
                                "${formatTime(schedule.timeMinutes)} · ${schedule.name} · ${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)} · ${if (schedule.isActive) "Activa" else "Pausada"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetSecondaryText
                            )
                        }
                        Button(onClick = onAddExisting, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Añadir otra comida") }
                        OutlinedButton(onClick = onEditPlan, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(18.dp)) { Text("Editar plan") }
                    }
                }
                FeedingPlanMode.EDIT -> {
                    Text("${state.planMeals.size} ${if (state.planMeals.size == 1) "comida" else "comidas"} en este plan", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    state.planMeals.forEachIndexed { index, draft ->
                        PlanMealEditorCard(
                            index = index,
                            draft = draft,
                            selectedDate = state.selectedDateEpochDay,
                            onChange = { transform -> onMealChange(draft.draftId, transform) },
                            onRemove = { onRemoveMeal(draft.draftId) },
                            context = context,
                            canRemove = state.planMeals.size > 1
                        )
                    }
                    OutlinedButton(onClick = onAddMeal, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir otra comida")
                    }
                    state.planErrorMessage?.let { FeedbackText(it, isError = true) }
                    state.planNoticeMessage?.let { FeedbackText(it) }
                    Text("Ajusta la porción con una persona adulta. Guardar el plan no acciona el dispensador.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                    Button(
                        onClick = onSave,
                        enabled = !state.isPlanSaving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
                    ) {
                        if (state.isPlanSaving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Guardar plan")
                    }
                    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(18.dp)) { Text("Cancelar") }
                }
                null -> Unit
            }
            if (state.planMode != FeedingPlanMode.EDIT) {
                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(18.dp)) { Text("Cerrar") }
            }
        }
    }
}

@Composable
private fun PlanMealEditorCard(
    index: Int,
    draft: FeedingPlanMealDraft,
    selectedDate: Long,
    onChange: (FeedingPlanMealDraft.() -> FeedingPlanMealDraft) -> Unit,
    onRemove: () -> Unit,
    context: android.content.Context,
    canRemove: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = if (index % 2 == 0) Color.White else PetSky),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Comida ${index + 1}", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.Bold)
                if (canRemove) TextButton(onClick = onRemove) { Text("Quitar") }
            }
            OutlinedTextField(
                value = draft.name,
                onValueChange = { value -> onChange { copy(name = value) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                label = { Text("Nombre") },
                placeholder = { Text("Primera comida") },
                singleLine = true,
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        val parts = draft.time.split(":")
                        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
                        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        android.app.TimePickerDialog(context, { _, h, m -> onChange { copy(time = "%02d:%02d".format(h, m)) } }, hour, minute, true).show()
                    },
                    modifier = Modifier.weight(0.85f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(draft.time.ifBlank { "Hora" })
                }
            }
            ChallengeAdvanceSelector(draft.notificationLeadMinutes) { minutes -> onChange { copy(notificationLeadMinutes = minutes) } }
            VisualPortionSelector(draft.portionLevel, { level -> onChange { copy(portionLevel = level, amountGrams = "") } }, title = "Porción de esta comida")
            if (draft.portionLevel == null && draft.amountGrams.isNotBlank()) Text("Registro anterior: ${draft.amountGrams} g. Elige una porción para actualizarlo.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { onChange { copy(advancedOpen = !advancedOpen) } }) {
                Text(if (draft.advancedOpen) "Ocultar opciones avanzadas" else "Opciones avanzadas")
            }
            if (draft.advancedOpen) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !draft.isOneTime && draft.daysOfWeekMask == DayOfWeekMask.ALL_DAYS,
                        onClick = { onChange { copy(isOneTime = false, daysOfWeekMask = DayOfWeekMask.ALL_DAYS) } },
                        label = { Text("Repetir todos los días") }
                    )
                    FilterChip(
                        selected = draft.isOneTime,
                        onClick = { onChange { copy(isOneTime = true, startDateEpochDay = startDateEpochDay ?: selectedDate, endDateEpochDay = null) } },
                        label = { Text("Una sola vez") }
                    )
                }
                if (!draft.isOneTime) {
                    FilterChip(
                        selected = draft.daysOfWeekMask != DayOfWeekMask.ALL_DAYS,
                        onClick = {
                            onChange {
                                copy(
                                    daysOfWeekMask = if (daysOfWeekMask == DayOfWeekMask.ALL_DAYS) DayOfWeekMask.fromDays(setOf(FeedingCalendarPlanner.isoWeekday(selectedDate)))
                                    else DayOfWeekMask.ALL_DAYS
                                )
                            }
                        },
                        label = { Text(if (draft.daysOfWeekMask == DayOfWeekMask.ALL_DAYS) "Elegir días" else "Días seleccionados") }
                    )
                    if (draft.daysOfWeekMask != DayOfWeekMask.ALL_DAYS) {
                        WeekdaySelector(DayOfWeekMask.toDays(draft.daysOfWeekMask)) { day ->
                            onChange {
                                val days = DayOfWeekMask.toDays(daysOfWeekMask).toMutableSet().apply { if (!add(day)) remove(day) }
                                copy(daysOfWeekMask = DayOfWeekMask.fromDays(days))
                            }
                        }
                    }
                }
                if (draft.isOneTime) {
                    OutlinedButton(
                        onClick = {
                            val date = draft.startDateEpochDay ?: selectedDate
                            val parts = FeedingCalendarPlanner.dateParts(date)
                            android.app.DatePickerDialog(context, { _, year, month, day -> onChange { copy(startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(year, month, day)) } }, parts.year, parts.month, parts.day).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Fecha: ${FeedingCalendarPlanner.formatDate(draft.startDateEpochDay ?: selectedDate)}")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            val parts = FeedingCalendarPlanner.dateParts(draft.startDateEpochDay ?: selectedDate)
                            android.app.DatePickerDialog(context, { _, year, month, day -> onChange { copy(startDateEpochDay = FeedingCalendarPlanner.dateEpochDay(year, month, day)) } }, parts.year, parts.month, parts.day).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(draft.startDateEpochDay?.let { "Inicia: ${FeedingCalendarPlanner.formatDate(it)}" } ?: "Añadir fecha de inicio (opcional)")
                    }
                    OutlinedButton(
                        onClick = {
                            if (draft.endDateEpochDay != null) onChange { copy(endDateEpochDay = null) }
                            else {
                                val parts = FeedingCalendarPlanner.dateParts(selectedDate)
                                android.app.DatePickerDialog(context, { _, year, month, day -> onChange { copy(endDateEpochDay = FeedingCalendarPlanner.dateEpochDay(year, month, day)) } }, parts.year, parts.month, parts.day).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(draft.endDateEpochDay?.let { "Finaliza: ${FeedingCalendarPlanner.formatDate(it)} · Quitar" } ?: "Añadir fecha de fin (opcional)")
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (draft.isActive) "Rutina activa" else "Rutina pausada", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Switch(checked = draft.isActive, onCheckedChange = { active -> onChange { copy(isActive = active) } })
                }
            } else {
                Text(
                    if (draft.isOneTime) "Comida única · ${draft.startDateEpochDay?.let(FeedingCalendarPlanner::formatDate) ?: "fecha pendiente"}"
                    else "Se repite todos los días",
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
        }
    }
}

@Composable
private fun DispenserConfigurationScreen(
    mqttMonitor: MqttViewModel,
    mealBusy: Boolean,
    onTestOpen: (Int) -> Unit,
    onBack: () -> Unit
) {
    MascotHeroCard(
        title = "Dispensador de comida",
        description = "Esta zona es para adultos. Revisa la conexión MQTT y usa la prueba de apertura cuando sea necesario.",
        tint = PetMint,
        mood = DogMood.Neutral
    )
    MqttMonitorPanel(mqttMonitor)
    DispenserTestPanel(mqttMonitor, mealBusy, onTestOpen)
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Volver") }
}

@Composable
private fun LearnScreen(
    modifier: Modifier = Modifier,
    state: LearnUiState,
    baseUrl: String,
    onSaveBaseUrl: (String) -> String?,
    onGoHome: () -> Unit,
    onQuestionChange: (String) -> Unit,
    onSendQuestion: () -> Unit,
    onRetry: () -> Unit
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var characterMode by rememberSaveable { mutableStateOf(true) }
    var serverDraft by remember(baseUrl) { mutableStateOf(baseUrl) }
    var configError by remember { mutableStateOf<String?>(null) }
    val messageListState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.isResponding) {
        if (state.messages.isNotEmpty()) messageListState.animateScrollToItem(state.messages.lastIndex)
    }
    Column(
        modifier = modifier.fillMaxSize().imePadding().padding(top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = PetSky) {
                IconButton(onClick = onGoHome, modifier = Modifier.testTag("chatHomeButton")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Inicio", tint = PetBlue)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Chat educativo", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(if (characterMode) "Pregunta y aprende jugando" else "Cuidados para perros y gatos", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
            Surface(shape = CircleShape, color = PetSky) {
                IconButton(onClick = { serverDraft = baseUrl; configError = null; showSettings = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Configurar Ollama", tint = PetBlue)
                }
            }
        }
        FilterChip(
            selected = characterMode,
            onClick = { characterMode = !characterMode },
            label = { Text(if (characterMode) "Ocultar personaje" else "Ver personaje") },
            leadingIcon = { Icon(Icons.Filled.Pets, contentDescription = null) },
            modifier = Modifier.testTag("chatCharacterMode")
        )
        if (characterMode) AnimatedGoldenRetrieverBubble(Modifier.weight(1f), state)
        if (!characterMode && state.messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateCard(title = "¿Qué quieres aprender?", description = "Escribe una pregunta sobre tu perro o gato.", illustration = R.drawable.pet_books)
            }
        } else if (!characterMode && state.messages.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = messageListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(state.messages) { message ->
                    val fromUser = message.role == "user"
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, if (fromUser) PetBorder else PetBorder.copy(alpha = 0.7f)),
                            color = if (fromUser) PetSky else Color.White
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (fromUser) "Tú" else "PetMin", style = MaterialTheme.typography.labelLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                                Text(message.content, style = MaterialTheme.typography.bodyLarge, color = PetText)
                            }
                        }
                    }
                }
            }
        }
        if (state.isResponding && !characterMode) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), color = PetBlue, strokeWidth = 2.dp)
                Text("PetMin está preparando una respuesta…", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
        }
        state.errorMessage?.let { error ->
            FeedbackText(error, isError = true)
            TextButton(onClick = onRetry, enabled = !state.isResponding) { Text("Reintentar") }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.question,
                onValueChange = onQuestionChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe aquí…") },
                enabled = !state.isResponding,
                minLines = 1,
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            Button(
                onClick = onSendQuestion,
                modifier = Modifier.heightIn(min = 52.dp),
                enabled = !state.isResponding && state.question.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) { Text("Enviar") }
        }
    }
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Conectar con Ollama") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Elige el emulador de Android Studio o escribe la dirección de tu computadora para un teléfono físico.")
                    OutlinedButton(
                        onClick = { serverDraft = OllamaConfig.EMULATOR_BASE_URL; configError = null },
                        modifier = Modifier.fillMaxWidth().testTag("ollamaEmulatorPreset")
                    ) { Text("Usar emulador de Android Studio") }
                    Text("Emulador: ${OllamaConfig.EMULATOR_BASE_URL}. Ollama debe estar ejecutándose en esta computadora.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                    OutlinedTextField(
                        value = serverDraft,
                        onValueChange = { serverDraft = it; configError = null },
                        modifier = Modifier.testTag("ollamaServerUrl"),
                        label = { Text("Dirección de Ollama") },
                        placeholder = { Text("http://IP-DE-LA-PC:11434") },
                        singleLine = true
                    )
                    Text("Teléfono físico: usa la IP de la computadora en la misma Wi-Fi; Ollama debe aceptar conexiones de red local. Guardar la dirección no confirma una conexión.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                    configError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    configError = onSaveBaseUrl(serverDraft)
                    if (configError == null) showSettings = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AnimatedGoldenRetrieverBubble(modifier: Modifier, state: LearnUiState) {
    val animation = rememberInfiniteTransition(label = "golden-chat")
    val bob by animation.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(1800), repeatMode = RepeatMode.Reverse),
        label = "golden-bob"
    )
    val lastAssistantIndex = state.messages.indexOfLast { it.role == "assistant" }
    val lastUserIndex = state.messages.indexOfLast { it.role == "user" }
    val currentQuestion = if (lastUserIndex > lastAssistantIndex) {
        state.messages.getOrNull(lastUserIndex)?.content
    } else if (lastAssistantIndex >= 0) {
        state.messages.take(lastAssistantIndex).lastOrNull { it.role == "user" }?.content
    } else null
    val answer = when {
        state.isResponding -> "Estoy pensando en una respuesta…"
        lastAssistantIndex >= 0 -> state.messages[lastAssistantIndex].content
        else -> "¡Hola! Pregúntame cómo cuidar mejor a tu mascota."
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val compact = maxHeight < 280.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!compact) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                PetDog(
                    Modifier.fillMaxHeight().widthIn(max = 320.dp).aspectRatio(1f).offset(y = bob.dp),
                    if (state.isResponding) DogMood.Neutral else DogMood.Happy
                )
            }
            Surface(
                modifier = if (compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, PetBorder),
                color = PetLemon
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tutor educativo", style = MaterialTheme.typography.labelLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                    currentQuestion?.let { question ->
                        Text("Tu pregunta", style = MaterialTheme.typography.labelMedium, color = PetSecondaryText)
                        Text(question, style = MaterialTheme.typography.bodyMedium, color = PetText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            answer,
                            Modifier.weight(1f).heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PetText
                        )
                        if (state.isResponding) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(3) { index ->
                                    val dotAlpha by animation.animateFloat(
                                        initialValue = 0.25f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            tween(420, delayMillis = index * 150),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "thinking-dot-$index"
                                    )
                                    Box(Modifier.size(7.dp).background(PetBlue.copy(alpha = dotAlpha), CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningGameScreen(
    state: LearnUiState,
    history: List<com.tecsup.petmin.data.FeedingOccurrenceEntity>,
    testInProgress: Boolean,
    onBack: () -> Unit,
    onNewQuiz: () -> Unit,
    onQuizSelect: (Int) -> Unit,
    onQuizRetry: () -> Unit,
    onQuizRestart: () -> Unit,
    onQuizRetrySave: () -> Unit,
    onCheckMealOpening: () -> Unit,
    onFreeQuizPortionChange: (Int) -> Unit,
    onCheckFreeOpening: () -> Unit
) {
    com.tecsup.petmin.ui.components.GameAnswerSounds(state)
    com.tecsup.petmin.ui.components.LearnStoreSettings()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = CircleShape, color = PetSky) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al chat", tint = PetText)
            }
        }
        Text("Juego de preguntas", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
    }
    if (state.mission == null || state.mission.missionStatus == "COMPLETED") {
        Button(
            onClick = onNewQuiz,
            enabled = !state.isGeneratingQuiz && !state.missionSaving && !state.servoInProgress && !state.quizAnswerSaving && !testInProgress,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("newFreeQuiz")
        ) {
            Icon(Icons.Filled.SportsEsports, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Nuevo reto libre")
        }
    }
    if (testInProgress) FeedbackText("Un adulto está probando el dispensador. Espera a que termine antes de seguir.")
    SectionHeading("Reto de preguntas")
    when {
        state.isGeneratingQuiz -> ContentCard(containerColor = PetSky) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Text("Preparando cinco preguntas…", style = MaterialTheme.typography.bodyLarge, color = PetText)
            }
        }
        state.quizGenerationError != null -> ContentCard(containerColor = PetPeach) {
            Text(state.quizGenerationError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onQuizRestart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Volver a intentarlo")
            }
        }
        state.quizQuestions.isEmpty() -> ContentCard(containerColor = PetPeach) {
            Text("No hay preguntas disponibles. Vuelve al chat e inténtalo otra vez.", style = MaterialTheme.typography.bodyMedium, color = PetText)
        }
        else -> {
            val questions = state.quizQuestions
            val quizQuestionIndex = state.quizQuestionIndex.coerceIn(questions.indices)
            val quizQuestion = questions[quizQuestionIndex]
            val quizPassed = quizQuestionIndex == questions.lastIndex && state.quizAnswered && state.quizCorrect == true
            val quizFinished = quizPassed && (state.mission == null || state.mission.missionStatus == "COMPLETED")
            state.quizNotice?.let { FeedbackText(it) }
            if (state.quizAnswerSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.quizAnswerError?.let {
                FeedbackText(it, isError = true)
                OutlinedButton(onClick = onQuizRetrySave, enabled = !state.quizAnswerSaving && !testInProgress) { Text("Reintentar guardar respuesta") }
            }
            if (state.mission == null && (!quizFinished || state.canCheckFreeOpening)) {
                QuizCard(color = PetSky) {
                    Text(
                        "Completa las cinco respuestas correctas para abrir la porción elegida. Esta apertura es adicional a las comidas programadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PetText
                    )
                    VisualPortionSelector(
                        state.freeQuizPortionLevel,
                        onFreeQuizPortionChange,
                        enabled = !state.servoInProgress && !testInProgress,
                        title = "Porción del reto libre"
                    )
                }
            }
            QuizProgressCard(quizQuestionIndex + 1, questions.size, state.quizCorrect)

            if (quizPassed) {
                QuizCard(PetCard) {
                    if (quizFinished) {
                        Text(
                            if (state.mission != null) "¡Misión completada! Ganaste 10 puntos. Revisa abajo la confirmación de apertura de esta comida." else "¡Terminaste el reto! Lograste ${state.quizScore} de ${questions.size} respuestas correctas.",
                            style = MaterialTheme.typography.titleLarge,
                            color = PetText,
                            fontWeight = FontWeight.Bold
                        )
                        state.missionSaveError?.let { FeedbackText(it, isError = true) }
                        if (state.servoInProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
                        state.servoNotice?.let { FeedbackText(it) }
                        if (state.canCheckMealOpening) {
                            OutlinedButton(
                                onClick = onCheckMealOpening,
                                enabled = !state.servoInProgress && !state.missionSaving && !testInProgress,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkMealOpening")
                            ) {
                                Text("Reconectar y solicitar apertura")
                            }
                        }
                        if (state.mission == null && state.canCheckFreeOpening) {
                            OutlinedButton(
                                onClick = onCheckFreeOpening,
                                enabled = state.freeQuizPortionLevel != null && !state.servoInProgress && !testInProgress,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkFreeQuizOpening")
                            ) {
                                Text("Solicitar apertura del reto libre")
                            }
                        }
                        Button(
                            onClick = onBack,
                            enabled = !state.servoInProgress && !state.missionSaving,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(50)
                        ) { Text("Volver a aprender") }
                    } else if (quizPassed) {
                        if (state.missionSaveError != null) {
                            FeedbackText(state.missionSaveError, isError = true)
                            OutlinedButton(onClick = onQuizRetrySave, enabled = !testInProgress, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50)) { Text("Reintentar guardar la misión") }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text("Guardando el resultado de la misión…", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                            }
                        }
                    }
                }
            } else {
                QuizCard(PetCard) {
                    state.mission?.let { mission ->
                        Text(
                            "Reto de la comida · ${java.text.SimpleDateFormat("dd/MM HH:mm", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(java.util.Date(mission.scheduledAtEpochMillis))}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Tu familia: ${state.completedMissions} retos · ${state.totalPoints} puntos", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    }
                    state.missionSaveError?.let {
                        FeedbackText(it, isError = true)
                        OutlinedButton(onClick = onQuizRetrySave, enabled = !state.missionSaving && !testInProgress) { Text("Reintentar guardar respuesta") }
                    }
                    Surface(shape = CircleShape, color = PetSky, contentColor = PetText) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(quizQuestion.topic, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text(quizQuestion.prompt, style = MaterialTheme.typography.headlineSmall, color = PetText, fontWeight = FontWeight.ExtraBold)
                    if (quizQuestion.source?.learnAttemptId != null && state.quizAnswered) {
                        Text("Usada · guardada en tu cuenta", style = MaterialTheme.typography.labelMedium, color = PetSecondaryText)
                    }
                    quizQuestion.options.forEachIndexed { index, option ->
                        val selected = state.quizSelectedAnswer == index
                        AnswerOption(
                            letter = ('A' + index).toString(),
                            text = option,
                            selected = selected,
                            enabled = !state.quizAnswered && !state.missionSaving && !state.servoInProgress && !state.quizAnswerSaving && !testInProgress,
                            result = state.quizCorrect.takeIf { state.quizAnswered && selected }
                        ) { onQuizSelect(index) }
                    }
                }

                AnimatedVisibility(
                    visible = state.quizAnswered && state.quizCorrect != null,
                    enter = fadeIn(animationSpec = tween(300)) + scaleIn(animationSpec = tween(300)),
                    exit = fadeOut(animationSpec = tween(300)) + shrinkVertically(animationSpec = tween(300))
                ) {
                    val correct = state.quizCorrect == true
                    QuizCard(if (correct) PetMint else PetPeach) {
                        Surface(
                            shape = CircleShape,
                            color = if (correct) QuizCorrect else MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ) {
                            Text(
                                if (correct) "¡Bien!" else "¡Vuélvelo a intentar!",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(shape = RoundedCornerShape(18.dp), color = PetCard, contentColor = PetText) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = QuizBlue)
                                Text(quizQuestion.explanation, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        if (correct && state.missionSaveError == null) {
                            Text(
                                if (state.missionSaving) "Guardando tu respuesta…" else "La siguiente pregunta aparecerá automáticamente…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetSecondaryText
                            )
                        } else if (state.quizCorrect == false) {
                            QuizAction("Intentar de nuevo", onQuizRetry, icon = Icons.Filled.Refresh)
                        }
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Volver al chat")
    }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showHistory = !showHistory },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("gameHistoryToggle")
    ) {
        Text(if (showHistory) "Ocultar historial y progreso" else "Historial y progreso")
    }
    if (showHistory) GameHistorySection(history)
}

private val QuizBlue = Color(0xFF00658D)
private val QuizCorrect = Color(0xFF176747)

@Composable
private fun QuizCard(color: Color, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBorder),
        color = color,
        shadowElevation = 2.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@Composable
private fun QuizProgressCard(question: Int, total: Int, correct: Boolean?) {
    val progress = question.toFloat() / total
    QuizCard(PetSky) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = PetCard, modifier = Modifier.size(56.dp)) {
                PetDog(
                    Modifier.padding(3.dp),
                    when (correct) {
                        true -> DogMood.Happy
                        false -> DogMood.Sad
                        null -> DogMood.Neutral
                    }
                )
            }
            Column(Modifier.weight(1f)) {
                Text("Perrito guía", style = MaterialTheme.typography.labelLarge, color = PetSecondaryText)
                Text("Reto de preguntas", style = MaterialTheme.typography.headlineSmall, color = PetText, fontWeight = FontWeight.ExtraBold)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Verified, contentDescription = null, tint = QuizBlue, modifier = Modifier.size(18.dp))
            Text("Pregunta $question de $total", style = MaterialTheme.typography.labelLarge, color = PetText)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.CenterStart) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(16.dp).clip(CircleShape),
                color = PetCyan,
                trackColor = PetCard,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Surface(
                modifier = Modifier.offset(x = (maxWidth - 26.dp).coerceAtLeast(0.dp) * progress).size(26.dp),
                shape = CircleShape,
                color = PetCard,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Pets, contentDescription = null, tint = QuizBlue, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun QuizAction(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = QuizBlue, contentColor = Color.White)
    ) {
        icon?.let {
            Icon(it, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GameHistorySection(history: List<com.tecsup.petmin.data.FeedingOccurrenceEntity>) {
    SectionHeading("Historial de alimentación")
    EmptyStateCard(
        title = "Aún no hay registros",
        description = "Todavía no hay mediciones de alimento entregado. Las respuestas del servo se muestran en el progreso de misiones.",
        illustration = R.drawable.pet_clipboard
    )
    SectionHeading("Progreso de misiones")
    if (history.isEmpty()) {
        EmptyStateCard(title = "Aún no hay misiones registradas", description = "Aquí verás las misiones de tus comidas y los resultados confirmados de las órdenes al servo.", illustration = R.drawable.pet_books)
    } else {
        history.forEach { mission ->
            val date = java.text.SimpleDateFormat("dd/MM · HH:mm", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(java.util.Date(mission.scheduledAtEpochMillis))
            ContentCard(containerColor = if (mission.missionStatus == "COMPLETED") PetMint else PetSky) {
                Text("Comida del $date", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                if (mission.feedingStatus.startsWith("SERVO_")) Text(
                    when (mission.feedingStatus) {
                        "SERVO_APPLIED" -> "ESP32 confirmó la orden de apertura; alimento no medido."
                        "SERVO_REJECTED" -> "Apertura rechazada por el ESP32."
                        "SERVO_NOT_SENT" -> "Apertura no enviada."
                        else -> "Intento registrado sin resultado confirmado. No se repetirá."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )

                Text(
                    if (mission.missionStatus == "COMPLETED") "Misión completada · ${mission.pointsAwarded} puntos educativos"
                    else "Misión en progreso · ${mission.correctAnswers} de ${mission.questionCount} respuestas correctas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            }
        }
    }
}

@Composable
private fun AnswerOption(
    letter: String,
    text: String,
    selected: Boolean,
    enabled: Boolean,
    result: Boolean?,
    onClick: () -> Unit
) {
    val accent = when (result) {
        true -> QuizCorrect
        false -> MaterialTheme.colorScheme.error
        null -> if (selected) QuizBlue else PetSecondaryText
    }
    val background = when (result) {
        true -> PetMint
        false -> Color(0xFFFFE9E6)
        null -> if (selected) PetSky else PetBackground
    }
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).semantics { this.selected = selected },
        shape = RoundedCornerShape(22.dp),
        enabled = enabled,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else PetBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = background,
            contentColor = PetText,
            disabledContainerColor = background,
            disabledContentColor = PetText
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Surface(shape = CircleShape, color = if (selected) accent else PetSky, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(letter, color = if (selected) Color.White else PetText, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textDecoration = if (result == false) TextDecoration.LineThrough else null
            )
            result?.let {
                Text(if (it) "Respuesta correcta" else "Respuesta incorrecta", color = accent, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            when {
                result == false -> Icons.Filled.Close
                selected -> Icons.Filled.Check
                else -> Icons.Filled.RadioButtonUnchecked
            },
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun ProfileScreen(
    state: PetProfileUiState,
    learnState: LearnUiState,
    onNameChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    MascotHeroCard(
        if (state.profile == null) "Un amigo especial" else "¡Qué alegría verte!",
        if (state.profile == null) "Cuéntanos un poquito sobre tu mascota." else "Puedes actualizar sus datos cuando lo necesites.",
        PetPeach
    )
    if (state.isLoading) {
        ContentCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Text("Cargando el perfil guardado...", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    } else if (state.loadErrorMessage != null) {
        ContentCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FeedbackText(state.loadErrorMessage, isError = true)
                OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            }
        }
    } else {
        if (state.profile == null) {
            EmptyStateCard(
                title = "Aún no has configurado tu mascota",
                description = "Pídele ayuda a una persona adulta para agregar sus datos.",
                illustration = R.drawable.pet_clipboard
            )
        } else {
            ContentCard(containerColor = PetSky) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.profile.name, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(state.profile.species, state.profile.ageYears?.let { "$it años" }).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PetSecondaryText
                    )
                }
            }
        }
    }

    if (!state.isLoading && state.loadErrorMessage == null) {
        SectionHeading(if (state.profile == null) "Información de la mascota" else "Editar información")
        ContentCard(containerColor = PetLemon) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nombre") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                    enabled = !state.isSaving && !state.isDeleting
                )
                OutlinedTextField(
                    value = state.species,
                    onValueChange = onSpeciesChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Especie") },
                    placeholder = { Text("Por ejemplo: perro, gato") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                    enabled = !state.isSaving && !state.isDeleting
                )
                OutlinedTextField(
                    value = state.age,
                    onValueChange = onAgeChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Edad (años, opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !state.isSaving && !state.isDeleting
                )
                state.errorMessage?.let { FeedbackText(it, isError = true) }
                state.noticeMessage?.let { FeedbackText(it) }
                if (state.isDeleting) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Eliminando perfil...", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    }
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = !state.isSaving && !state.isDeleting,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Guardando...")
                    } else {
                        Text(if (state.profile == null) "Guardar perfil" else "Guardar cambios")
                    }
                }
                if (state.profile != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = !state.isSaving && !state.isDeleting
                    ) {
                        Text("Eliminar perfil")
                    }
                }
            }
        }
    }

    SectionHeading("Aprendizaje")
    ContentCard(containerColor = PetMint) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.pet_books), contentDescription = null, modifier = Modifier.size(width = 100.dp, height = 86.dp), contentScale = ContentScale.Fit)
            Box(Modifier.width(2.dp).height(68.dp).background(Color.White, RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Tus retos y puntos", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                if (learnState.progressErrorMessage != null) FeedbackText(learnState.progressErrorMessage, isError = true)
                else if (learnState.progressLoading) Text("Cargando tu progreso…")
                else Text("Has completado ${learnState.completedMissions} retos y ganado ${learnState.totalPoints} puntos.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar perfil") },
            text = { Text("Se eliminará la información guardada de tu mascota en este dispositivo.") },
            confirmButton = {
                TextButton(
                    enabled = !state.isDeleting,
                    onClick = {
                        onDelete()
                        confirmDelete = false
                    }
                ) {
                    if (state.isDeleting) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Eliminar")
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SectionHeading(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = CircleShape, color = PetSky) {
            Icon(Icons.Filled.Pets, null, Modifier.padding(7.dp).size(18.dp), tint = PetBlue)
        }
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WeekdaySelector(selectedDays: Set<Int>, onToggle: (Int) -> Unit) {
    val days = listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        days.forEach { (day, label) ->
            val selected = day in selectedDays
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onToggle(day) }.semantics {
                    contentDescription = mapOf(1 to "Lunes", 2 to "Martes", 3 to "Miércoles", 4 to "Jueves", 5 to "Viernes", 6 to "Sábado", 7 to "Domingo").getValue(day)
                    this.selected = selected
                },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) PetBlue else Color.White,
                border = BorderStroke(1.dp, if (selected) PetBlue else PetBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(label, color = if (selected) Color.White else PetText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    Text("Lun · Mar · Mié · Jue · Vie · Sáb · Dom", style = MaterialTheme.typography.labelSmall, color = PetSecondaryText)
}

private fun formatWeekdays(mask: Int): String {
    val names = mapOf(1 to "Lun", 2 to "Mar", 3 to "Mié", 4 to "Jue", 5 to "Vie", 6 to "Sáb", 7 to "Dom")
    return DayOfWeekMask.toDays(mask).sorted().mapNotNull(names::get).joinToString(" · ")
}

@Composable
private fun FeedbackText(message: String, isError: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else PetSky
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else PetBlue
            )
            Text(
                message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else PetText
            )
        }
    }
}

private fun formatTime(timeMinutes: Int): String =
    "%02d:%02d".format(timeMinutes / 60, timeMinutes % 60)

@Composable
private fun ContentCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PetCard,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun EmptyStateCard(icon: ImageVector? = null, title: String, description: String, illustration: Int? = null) {
    ContentCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (illustration != null) {
                Image(painterResource(illustration), contentDescription = null, modifier = Modifier.size(width = 86.dp, height = 82.dp), contentScale = ContentScale.Fit)
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = PetCyan, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PetText)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    }
}