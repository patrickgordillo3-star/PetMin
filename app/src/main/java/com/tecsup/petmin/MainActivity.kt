package com.tecsup.petmin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.petmin.data.AndroidFreeQuizOpeningClaims
import com.tecsup.petmin.data.DayOfWeekMask
import com.tecsup.petmin.data.FeedingCalendarPlanner
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.FeedingNotificationAccess
import com.tecsup.petmin.data.FeedingOccurrenceEntity
import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.FreeQuizOpeningClaims
import com.tecsup.petmin.data.MealServoRepository
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinReminderScheduler
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.ScheduledMeal
import com.tecsup.petmin.data.VisualPortion
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.esp32.UnavailableEsp32Transport
import com.tecsup.petmin.data.learn.LearnStoreConfig
import com.tecsup.petmin.data.learn.LearnStoreRepository
import com.tecsup.petmin.data.ollama.DefaultOllamaChatRepository
import com.tecsup.petmin.data.ollama.SharedPreferencesQuizQuestionHistory
import com.tecsup.petmin.data.ollama.SmartPetMinChatApi
import com.tecsup.petmin.ui.auth.AuthenticationGate
import com.tecsup.petmin.ui.components.ChallengeAdvanceSelector
import com.tecsup.petmin.ui.components.ChildFriendlyHero
import com.tecsup.petmin.ui.components.DispenserTestPanel
import com.tecsup.petmin.ui.components.DogMood
import com.tecsup.petmin.ui.components.FeedingNotificationSettings
import com.tecsup.petmin.ui.components.GameAnswerSounds
import com.tecsup.petmin.ui.components.LearnStoreSettings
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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
                    AuthenticationGate { user, signOut ->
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        missionLaunch.value = intent.toMealMissionLaunch()
        widgetLaunch.value = intent.getBooleanExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, false)
    }
}

private data class MealMissionLaunch(val scheduleId: Long, val scheduledAtEpochMillis: Long, val accountUid: String?)

private fun Intent.toMealMissionLaunch(): MealMissionLaunch? {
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
    val learnStore = remember(context) {
        LearnStoreRepository(
            baseUrl = { LearnStoreConfig.baseUrl(context) }
        )
    }
    val learnRepository = remember(context) {
        DefaultOllamaChatRepository(
            SmartPetMinChatApi(),
            questionHistory = SharedPreferencesQuizQuestionHistory(
                context.getSharedPreferences("petmin_education", Context.MODE_PRIVATE)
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
        val localClaims = AndroidFreeQuizOpeningClaims(context)
        MealServoRepository(
            db.mealServoDao(),
            db.feedingOccurrenceDao(),
            db.feedingScheduleDao(),
            mqttMonitor.repository,
            freeQuizClaims = FreeQuizOpeningClaims { id ->
                learnStore.claimFreeOpening(id) && localClaims.claim(id)
            }
        )
    }
    val factory = remember(repository, feedingMissionRepository, reminderScheduler, learnRepository, dispenserConfigRepository, dispenserConnectionRepository, mealServoRepository) {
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
            shape = RoundedCornerShape(28.dp),
            containerColor = Color.White,
            icon = {
                Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = PetBlue)
                    }
                }
            },
            title = { Text("Cuenta de la familia", fontWeight = FontWeight.Bold, color = PetText) },
            text = {
                Text(
                    "$accountEmail\n\nLos perfiles y horarios de esta cuenta se guardan en este teléfono. Al cerrar sesión se ocultarán tus datos y se pausarán sus avisos locales. La programación ya confirmada en el ESP32 permanece en la placa.",
                    color = PetSecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAccount = false; onSignOut() },
                    enabled = !learnState.missionSaving && !learnState.servoInProgress && !accountControls.busy,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
                ) { Text("Cerrar sesión", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAccount = false }) {
                    Text("Volver", color = PetSecondaryText, fontWeight = FontWeight.SemiBold)
                }
            }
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
    val missionLifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(feedingViewModel, missionLifecycle) {
        missionLifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                dueChallengeMeal = feedingViewModel.dueMeal()
                delay(1_000)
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
                        val occurrenceId = FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis)
                        val currentMission = learnViewModel.uiState.value.mission
                        selected = PetTab.Game
                        showDispenserConfig = false
                        if (currentMission?.occurrenceId != occurrenceId || currentMission.missionStatus == "COMPLETED") {
                            learnViewModel.startMission(meal.schedule.id, meal.scheduledAtEpochMillis, meal.schedule.amountGrams, meal.schedule.portionLevel, meal.schedule.notificationLeadMinutes)
                        }
                    },
                    icon = { Icon(Icons.Filled.SportsEsports, contentDescription = null) },
                    text = { Text("¡Reto listo!", fontWeight = FontWeight.ExtraBold) },
                    shape = CircleShape,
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
                border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
                shadowElevation = 10.dp
            ) {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    PetTab.entries.forEach { tab ->
                        val isSelected = selected == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                selected = tab
                                showDispenserConfig = false
                            },
                            modifier = Modifier.testTag("tab${tab.name}"),
                            icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(23.dp)) },
                            label = {
                                Text(
                                    tab.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PetBlue,
                                selectedTextColor = PetBlue,
                                indicatorColor = PetSky,
                                unselectedIconColor = PetSecondaryText,
                                unselectedTextColor = PetSecondaryText
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        val bottomInset = WindowInsets.ime.union(
            WindowInsets(bottom = padding.calculateBottomPadding())
        )
        ScreenContent(
            tab = selected,
            automaticState = automaticState,
            onSyncAutomatic = automaticFeeding::requestSync,
            lastAutoAt = deviceState.lastAutoAt,
            lastAutoStatus = deviceState.lastAutoStatus,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .windowInsetsPadding(bottomInset),
            onNavigate = { selected = it; showDispenserConfig = false },
            showDispenserConfig = showDispenserConfig,
            onOpenDispenserConfig = { showDispenserConfig = true },
            onCloseDispenserConfig = { showDispenserConfig = false },
            profileState = profileState,
            feedingState = feedingState,
            profileViewModel = profileViewModel,
            feedingViewModel = feedingViewModel,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val settingsIntent =
                        FeedingNotificationAccess.notificationSettings(
                            context
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    runCatching { context.startActivity(settingsIntent) }
                        .onFailure { feedingViewModel.rescheduleReminders() }
                }
            },
            learnState = learnState,
            learnViewModel = learnViewModel,
            dispenserViewModel = dispenserViewModel,
            mqttMonitor = mqttMonitor,
            accountControls = accountControls
        )
    }
}

@Composable
private fun PetMinBrand(onOpenDispenserConfig: () -> Unit, onOpenAccount: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.8f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = PetSky,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
            ) {
                IconButton(onClick = onOpenAccount, modifier = Modifier.testTag("accountSettings")) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = "Cuenta de la familia",
                        tint = PetBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            PetMinLogo(
                Modifier
                    .align(Alignment.Center)
                    .size(width = 176.dp, height = 50.dp),
                horizontal = true
            )
            Surface(
                shape = CircleShape,
                color = PetSky,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
            ) {
                IconButton(
                    onClick = onOpenDispenserConfig,
                    modifier = Modifier.testTag("dispenserSettings")
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Configuración del dispensador",
                        tint = PetBlue,
                        modifier = Modifier.size(20.dp)
                    )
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
    onOpenDispenserConfig: () -> Unit,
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
    accountControls: MqttControlsState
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
            onGoHome = { onNavigate(PetTab.Home) },
            onQuestionChange = learnViewModel::updateQuestion,
            onSendQuestion = learnViewModel::sendQuestion,
            onRetry = learnViewModel::retryLastQuestion,
        )
        return
    }
    Column(
        modifier.fillMaxSize()
            .verticalScroll(screenScrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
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
            PetTab.Home -> HomeScreen(
                onNavigate = onNavigate,
                onOpenDispenserConfig = onOpenDispenserConfig,
                profileState = profileState,
                feedingState = feedingState,
                learnState = learnState,
                automaticState = automaticState
            )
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
                val testInProgress = accountControls.testInProgress
                LearningGameScreen(
                    state = learnState,
                    history = feedingState.missionHistory,
                    testInProgress = testInProgress,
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
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HomeScreen(
    onNavigate: (PetTab) -> Unit,
    onOpenDispenserConfig: () -> Unit,
    profileState: PetProfileUiState,
    feedingState: FeedingUiState,
    learnState: LearnUiState,
    automaticState: AutomaticFeedingUiState
) {
    val pet = profileState.profile
    val heroTitle = when {
        profileState.isLoading -> "¡Hola, cuidador!"
        pet != null -> "¡Hola, cuidador de ${pet.name}!"
        else -> "¡Hola, cuidador!"
    }
    val heroDescription = when {
        profileState.isLoading -> "Cargando datos de tu mascota…"
        pet != null -> listOfNotNull(
            pet.species,
            pet.ageYears?.let { "$it años" }
        ).joinToString(" · ").ifBlank { "Todo listo para cuidar a ${pet.name} hoy." }
        else -> "Aún no registraste a tu mascota. Toca aquí para agregar sus datos."
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!profileState.isLoading && pet == null) {
                    Modifier.clickable { onNavigate(PetTab.Profile) }
                } else {
                    Modifier
                }
            )
    ) {
        MascotHeroCard(heroTitle, heroDescription, PetSky)
    }

    val now = System.currentTimeMillis()
    val nextMeal = feedingState.schedules.filter { it.isActive }.mapNotNull { schedule ->
        runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull()
    }.minByOrNull { it.second.scheduledAtEpochMillis }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigate(PetTab.Feeding) }
            .testTag("homeNextMeal"),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = PetMint),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.85f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = PetBlue, modifier = Modifier.size(14.dp))
                        Text(
                            "PRÓXIMA COMIDA",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ver comidas",
                            tint = PetBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (feedingState.isLoading || feedingState.loadErrorMessage != null) {
                Text(
                    if (feedingState.isLoading) "Cargando los horarios…" else "No se pudieron consultar los horarios.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PetText
                )
            } else if (nextMeal == null) {
                Text(
                    "Sin horario programado",
                    style = MaterialTheme.typography.titleLarge,
                    color = PetText,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Aún sin horario. Pide ayuda a un adulto para crear un plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            } else {
                val (schedule, occurrence) = nextMeal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            schedule.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = PetText,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            SimpleDateFormat("EEE d MMM · hh:mm a", Locale.forLanguageTag("es-PE"))
                                .format(Date(occurrence.scheduledAtEpochMillis))
                                .replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            VisualPortion.description(schedule.amountGrams, schedule.portionLevel),
                            style = MaterialTheme.typography.bodySmall,
                            color = PetSecondaryText
                        )
                    }
                    if (schedule.portionLevel != null) {
                        VisualPortionPlate(schedule.portionLevel, Modifier.size(62.dp))
                    } else {
                        Image(
                            painterResource(R.drawable.pet_food_bowl),
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }

    SectionHeading("Explora y juega")

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickLinkCard(
            modifier = Modifier.weight(1f).testTag("homeLearn"),
            title = "Aprender",
            subtitle = "Tutor IA",
            illustration = R.drawable.pet_books,
            color = PetLemon
        ) { onNavigate(PetTab.Learn) }
        QuickLinkCard(
            modifier = Modifier.weight(1f).testTag("homeGame"),
            title = "Juego",
            subtitle = "Retos y puntos",
            illustration = R.drawable.pet_play_toy,
            color = PetLilac
        ) { onNavigate(PetTab.Game) }
    }

    SectionHeading("Tu avance y equipo")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigate(PetTab.Game) }
            .testTag("homeProgressCard"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = PetLemon, modifier = Modifier.size(50.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.School, contentDescription = null, tint = PetBlue, modifier = Modifier.size(26.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Progreso educativo", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    if (!learnState.progressLoading && learnState.progressErrorMessage == null) {
                        Surface(shape = CircleShape, color = PetSky) {
                            Text(
                                "${learnState.totalPoints} pts",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Text(
                    when {
                        learnState.progressErrorMessage != null -> "No se pudo cargar el progreso."
                        learnState.progressLoading -> "Consultando retos y puntos…"
                        else -> "${learnState.completedMissions} retos completados · ${learnState.totalPoints} puntos"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Ir a retos", tint = PetBlue, modifier = Modifier.size(20.dp))
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDispenserConfig() }
            .testTag("homeDispenserCard"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, if (automaticState.confirmed) PetBlue.copy(alpha = 0.25f) else PetBorder),
        colors = CardDefaults.cardColors(containerColor = if (automaticState.confirmed) PetSky else PetPeach),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.size(50.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = PetBlue, modifier = Modifier.size(26.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Dispensador ESP32", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (automaticState.confirmed) Color(0xFF16A34A) else Color(0xFFD97706))
                    )
                }
                Text(
                    if (automaticState.confirmed) "Horarios sincronizados y confirmados"
                    else "Pendiente de sincronizar horarios",
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir configuración del dispensador", tint = PetBlue, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun QuickLinkCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    illustration: Int,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.heightIn(min = 168.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(width = 88.dp, height = 72.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                    Image(
                        painterResource(illustration),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.85f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = PetBlue, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir $title", tint = PetBlue, modifier = Modifier.size(14.dp))
                }
            }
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

    MascotHeroCard(
        "Rutinas con cariño",
        "El reto abre antes de comer. Juega con tu familia: la comida conserva su propio horario.",
        PetMint, DogMood.Neutral
    )

    ContentCard(containerColor = if (automaticState.confirmed) PetMint else PetPeach) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Programación del dispensador", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.85f)) {
                Text(
                    if (automaticState.confirmed) "Sincronizado" else "Pendiente",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (automaticState.confirmed) QuizCorrect else PetBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            if (automaticState.confirmed) "Revisa la confirmación del plan y la compatibilidad del ESP32 con apertura por reto."
            else "Pide a un adulto que revise la confirmación de los horarios en los ajustes.",
            style = MaterialTheme.typography.bodyMedium,
            color = PetText
        )
        if (showAdultControls) {
            Text(automaticState.message, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            if (automaticState.canSync) {
                Button(
                    onClick = onSyncAutomatic,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
                ) {
                    Text("Confirmar y sincronizar horarios", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (showAdultControls && lastAutoAt != null) {
            val at = SimpleDateFormat("dd/MM hh:mm a", LocalConfiguration.current.locales[0]).format(
                Date(lastAutoAt * 1000)
            )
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
        OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) { Text("Reintentar carga") }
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
        Surface(shape = CircleShape, color = PetSky) {
            Text(
                "${dailyMeals.size} ${if (dailyMeals.size == 1) "comida" else "comidas"}",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = PetBlue,
                fontWeight = FontWeight.Bold
            )
        }
    }
    if (!state.isLoading && state.loadErrorMessage == null) ContentCard(containerColor = PetSky) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${dailySummary.mealCount} comidas programadas", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.Bold)
                Text("Rutinas activas para este día", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                Text(
                    if (dailySummary.hasVisualPortions) "A ojo" else "${dailySummary.activeScheduledGrams} g",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = PetBlue,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text("Total programado; no indica alimento dispensado.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
    }
    OutlinedButton(
        onClick = { showAdultControls = !showAdultControls },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, PetBlue.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (showAdultControls) PetSky else Color.White,
            contentColor = PetBlue
        )
    ) {
        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (showAdultControls) "Cerrar ajustes para adultos" else "Ajustes para adultos", fontWeight = FontWeight.Bold)
    }
    if (showAdultControls) {
        ContentCard(containerColor = PetSky) {
            Text("Programación de comidas", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Text("Una persona adulta puede elegir horarios y porciones. Consulta con un veterinario para definir la cantidad adecuada.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            Button(
                onClick = onNewSchedule,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("newFeedingFab"),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Programar comida", fontWeight = FontWeight.Bold)
            }
            FeedingNotificationSettings(
                onRequestNotifications,
                onRefresh = onRefreshReminders
            )
        }
    }
    if (state.isLoading) CircularProgressIndicator(color = PetBlue)
    if (dailyMeals.isEmpty() && !state.isLoading && state.loadErrorMessage == null) {
        ContentCard(containerColor = PetSky) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                mission = state.missionHistory.firstOrNull { it.occurrenceId == FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis) },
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
            onClose = onPlanClose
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
            onCancel = { onCancel() }
        )
    }

    pendingDelete?.let { schedule ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color.White,
            title = { Text("Eliminar horario", fontWeight = FontWeight.Bold, color = PetText) },
            text = { Text("¿Quieres eliminar el horario de ${formatTime(schedule.timeMinutes)}?", color = PetSecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(schedule)
                        pendingDelete = null
                    },
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                ) { Text("Eliminar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar", color = PetSecondaryText, fontWeight = FontWeight.SemiBold)
                }
            }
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
    val monthDate = Date(monthEpochDay * 86_400_000L)
    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-PE")).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(monthDate)
        .replaceFirstChar { it.uppercase() }
    val today = FeedingCalendarPlanner.today()
    ContentCard(containerColor = Color.White) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(36.dp)) {
                IconButton(onClick = { onMoveMonth(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes anterior", tint = PetBlue, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                monthLabel,
                modifier = Modifier.weight(1f).padding(start = 6.dp),
                style = MaterialTheme.typography.titleMedium,
                color = PetText,
                fontWeight = FontWeight.ExtraBold
            )
            Surface(
                shape = CircleShape,
                color = PetSky,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onToday)
            ) {
                Text(
                    "Hoy",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = PetBlue,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(36.dp)) {
                IconButton(onClick = { onMoveMonth(1) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes siguiente", tint = PetBlue, modifier = Modifier.size(18.dp))
                }
            }
        }
        val weekdayLabels = listOf("L", "M", "X", "J", "V", "S", "D")
        Row(Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = PetSecondaryText, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = if (selected) PetBlue else Color.Transparent,
                            border = if (cell.epochDay == today && !selected) BorderStroke(1.5.dp, PetBlue) else null,
                            shadowElevation = if (selected) 2.dp else 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    FeedingCalendarPlanner.dateParts(cell.epochDay).day.toString(),
                                    color = when { selected -> Color.White; !cell.belongsToMonth -> PetSecondaryText; else -> PetText },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected || cell.epochDay == today) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        Box(
                            Modifier.size(6.dp).background(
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
    mission: FeedingOccurrenceEntity?,
    showAdultControls: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActiveChange: (Boolean) -> Unit
) {
    val schedule = meal.schedule
    ContentCard(containerColor = if (schedule.isActive) PetMint else PetSky) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(5.dp).height(98.dp).background(if (schedule.isActive) PetBlue else PetBorder, RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = CircleShape, color = Color.White) {
                        Text(
                            formatTime(schedule.timeMinutes),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = PetBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (schedule.isActive) PetSky else Color.White.copy(alpha = 0.75f)
                    ) {
                        Text(
                            when {
                                !schedule.isActive -> "Pausada"
                                mission?.missionStatus == "COMPLETED" -> "Completada"
                                else -> "Activa"
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (schedule.isActive) PetBlue else PetSecondaryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(schedule.name, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(
                    "${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)} · ${if (schedule.isOneTime) "Comida única" else "Cada " + formatWeekdays(schedule.daysOfWeekMask)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
                Text(
                    when (mission?.missionStatus) {
                        "COMPLETED" -> "Misión educativa completada · ${mission.pointsAwarded} puntos"
                        "IN_PROGRESS" -> "Misión educativa en progreso"
                        else -> "Misión educativa disponible"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PetText
                )
            }
            if (schedule.portionLevel != null) {
                VisualPortionPlate(schedule.portionLevel, Modifier.size(64.dp))
            } else {
                Image(painterResource(R.drawable.pet_food_bowl), contentDescription = null, modifier = Modifier.size(56.dp), contentScale = ContentScale.Fit)
            }
        }
        if (showAdultControls) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(PetBorder.copy(alpha = 0.7f)))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${if (schedule.isActive) "Activa" else "Pausada"} · reto ${schedule.notificationLeadMinutes} min antes",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetSecondaryText
                    )
                    Switch(
                        checked = schedule.isActive,
                        onCheckedChange = onActiveChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PetBlue)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(50.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        Text("Editar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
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
    onCancel: () -> Unit
) {
    var showEndDate by remember(state.editingId, state.endDateEpochDay) { mutableStateOf(state.endDateEpochDay != null) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        val parts = state.time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        PetMinTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { formatted24h ->
                onTimeChange(formatted24h)
                showTimePicker = false
            }
        )
    }

    if (showStartDatePicker) {
        PetMinDatePickerDialog(
            initialEpochDay = state.draftDateEpochDay,
            title = if (state.isOneTime) "Fecha de la comida" else "Fecha de inicio",
            onDismiss = { showStartDatePicker = false },
            onConfirm = { epochDay ->
                onDraftDate(epochDay)
                showStartDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        PetMinDatePickerDialog(
            initialEpochDay = state.endDateEpochDay ?: state.draftDateEpochDay,
            title = "Fecha de finalización",
            onDismiss = { showEndDatePicker = false },
            onConfirm = { epochDay ->
                onEndDate(epochDay)
                showEndDatePicker = false
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onCancel, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = PetBackground) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.88f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("PROGRAMACIÓN", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text(if (state.editingId == null) "Nueva comida" else "Editar comida", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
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
                FilterChip(
                    selected = state.isOneTime,
                    onClick = { onOneTimeChange(true) },
                    label = { Text("Una sola vez") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PetSky, selectedLabelColor = PetBlue)
                )
                FilterChip(
                    selected = !state.isOneTime,
                    onClick = { onOneTimeChange(false) },
                    label = { Text("Cada semana") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PetSky, selectedLabelColor = PetBlue)
                )
            }
            OutlinedButton(
                onClick = { showStartDatePicker = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
            ) {
                Text(
                    "Fecha ${if (state.isOneTime) "de la comida" else "de inicio"}: ${FeedingCalendarPlanner.formatDate(state.draftDateEpochDay)}",
                    color = PetText,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text("Hora programada", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
            ) {
                Icon(Icons.Filled.AccessTime, contentDescription = null, tint = PetBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.time.isBlank()) "Seleccionar hora (AM / PM)" else formatTimeString12h(state.time),
                    color = PetText,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (!state.isOneTime) {
                Text("Se repite en", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
                WeekdaySelector(state.selectedWeekdays, onWeekdayToggle)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Definir fecha de finalización", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Switch(checked = showEndDate, onCheckedChange = { enabled -> showEndDate = enabled; onEndDate(if (enabled) state.draftDateEpochDay else null) })
                }
                if (showEndDate) {
                    OutlinedButton(
                        onClick = { showEndDatePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                    ) {
                        Text(
                            "Finaliza: ${FeedingCalendarPlanner.formatDate(state.endDateEpochDay ?: state.draftDateEpochDay)}",
                            color = PetText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
            Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) {
                Text(if (state.isSaving) "Guardando…" else if (state.editingId == null) "Guardar comida" else "Guardar cambios", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onCancel, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(50.dp)) { Text("Cancelar") }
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
    onClose: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PetBackground
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("ALIMENTACIÓN", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                        Text("Plan de alimentación", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                        Text("Organiza las comidas de tu mascota.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    }
                    PetDog(Modifier.size(width = 64.dp, height = 70.dp), DogMood.Happy)
                }
            }

            when (state.planMode) {
                FeedingPlanMode.CHOOSE_COUNT -> item {
                    ContentCard(containerColor = Color.White) {
                        Text("¿Cuántas comidas quieres programar al día?", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        Text("Puedes añadir o quitar comidas después. Esta elección no es una recomendación veterinaria.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { onCount(2) }, modifier = Modifier.weight(1f).heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp)) { Text("2 comidas", fontWeight = FontWeight.Bold) }
                            OutlinedButton(onClick = { onCount(3) }, modifier = Modifier.weight(1f).heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp)) { Text("3 comidas", fontWeight = FontWeight.Bold) }
                        }
                        Button(onClick = onCustomize, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Personalizar", fontWeight = FontWeight.Bold) }
                    }
                }
                FeedingPlanMode.EXISTING -> item {
                    ContentCard(containerColor = Color.White) {
                        Text("Tu plan actual", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        state.schedules.sortedBy { it.timeMinutes }.forEach { schedule ->
                            Text("${formatTime(schedule.timeMinutes)} · ${schedule.name} · ${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)} · ${if (schedule.isActive) "Activa" else "Pausada"}", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                        }
                        Button(onClick = onAddExisting, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Añadir otra comida", fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = onEditPlan, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(18.dp)) { Text("Editar plan", fontWeight = FontWeight.Bold) }
                    }
                }
                FeedingPlanMode.EDIT -> {
                    item {
                        Text("${state.planMeals.size} ${if (state.planMeals.size == 1) "comida" else "comidas"} en este plan", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    }
                    items(state.planMeals.size, key = { state.planMeals[it].draftId }) { index ->
                        val draft = state.planMeals[index]
                        PlanMealEditorCard(
                            index = index,
                            draft = draft,
                            selectedDate = state.selectedDateEpochDay,
                            onChange = { transform -> onMealChange(draft.draftId, transform) },
                            onRemove = { onRemoveMeal(draft.draftId) },
                            canRemove = state.planMeals.size > 1
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onAddMeal, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(18.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Añadir otra comida", fontWeight = FontWeight.Bold)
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
                                else Text("Guardar plan", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(50.dp)) { Text("Cancelar") }
                        }
                    }
                }
                null -> Unit
            }
            if (state.planMode != FeedingPlanMode.EDIT) {
                item {
                    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(50.dp)) { Text("Cerrar") }
                }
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
    canRemove: Boolean
) {
    var showTimePicker by remember { mutableStateOf(false) }
    var showSingleDatePicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        val parts = draft.time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        PetMinTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { formatted24h ->
                onChange { copy(time = formatted24h) }
                showTimePicker = false
            }
        )
    }

    if (showSingleDatePicker) {
        PetMinDatePickerDialog(
            initialEpochDay = draft.startDateEpochDay ?: selectedDate,
            title = "Fecha de la comida",
            onDismiss = { showSingleDatePicker = false },
            onConfirm = { epochDay ->
                onChange { copy(startDateEpochDay = epochDay) }
                showSingleDatePicker = false
            }
        )
    }

    if (showStartDatePicker) {
        PetMinDatePickerDialog(
            initialEpochDay = draft.startDateEpochDay ?: selectedDate,
            title = "Fecha de inicio",
            onDismiss = { showStartDatePicker = false },
            onConfirm = { epochDay ->
                onChange { copy(startDateEpochDay = epochDay) }
                showStartDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        PetMinDatePickerDialog(
            initialEpochDay = draft.endDateEpochDay ?: selectedDate,
            title = "Fecha de finalización",
            onDismiss = { showEndDatePicker = false },
            onConfirm = { epochDay ->
                onChange { copy(endDateEpochDay = epochDay) }
                showEndDatePicker = false
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = if (index % 2 == 0) Color.White else PetSky),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(shape = CircleShape, color = if (index % 2 == 0) PetSky else Color.White) {
                    Text(
                        "Comida ${index + 1}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (canRemove) TextButton(onClick = onRemove) { Text("Quitar", color = MaterialTheme.colorScheme.error) }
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
            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
            ) {
                Icon(Icons.Filled.AccessTime, contentDescription = null, tint = PetBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (draft.time.isBlank()) "Seleccionar hora (AM / PM)" else formatTimeString12h(draft.time),
                    color = PetText,
                    fontWeight = FontWeight.SemiBold
                )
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
                        onClick = { onChange { copy(daysOfWeekMask = if (daysOfWeekMask == DayOfWeekMask.ALL_DAYS) DayOfWeekMask.fromDays(setOf(FeedingCalendarPlanner.isoWeekday(selectedDate))) else DayOfWeekMask.ALL_DAYS) } },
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
                        onClick = { showSingleDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                    ) {
                        Text("Fecha: ${FeedingCalendarPlanner.formatDate(draft.startDateEpochDay ?: selectedDate)}")
                    }
                } else {
                    OutlinedButton(
                        onClick = { showStartDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                    ) {
                        Text(draft.startDateEpochDay?.let { "Inicia: ${FeedingCalendarPlanner.formatDate(it)}" } ?: "Añadir fecha de inicio (opcional)")
                    }
                    OutlinedButton(
                        onClick = {
                            if (draft.endDateEpochDay != null) onChange { copy(endDateEpochDay = null) }
                            else showEndDatePicker = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PetMinDatePickerDialog(
    initialEpochDay: Long,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialEpochDay * 86_400_000L
    )

    val dateColors = DatePickerDefaults.colors(
        containerColor = Color.White,
        titleContentColor = PetBlue,
        headlineContentColor = PetText,
        weekdayContentColor = PetSecondaryText,
        subheadContentColor = PetText,
        yearContentColor = PetText,
        currentYearContentColor = PetBlue,
        selectedYearContentColor = Color.White,
        selectedYearContainerColor = PetBlue,
        dayContentColor = PetText,
        selectedDayContentColor = Color.White,
        selectedDayContainerColor = PetBlue,
        todayContentColor = PetBlue,
        todayDateBorderColor = PetBlue
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        colors = DatePickerDefaults.colors(containerColor = Color.White),
        confirmButton = {
            Button(
                onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis ?: (initialEpochDay * 86_400_000L)
                    onConfirm(Math.floorDiv(selectedMillis, 86_400_000L))
                },
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Aceptar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = RoundedCornerShape(50.dp)) {
                Text("Cancelar", color = PetSecondaryText, fontWeight = FontWeight.SemiBold)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = dateColors,
            title = {
                Text(
                    text = title.uppercase(),
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = PetBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PetMinTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    val pickerColors = TimePickerDefaults.colors(
        clockDialColor = PetSky,
        clockDialSelectedContentColor = Color.White,
        clockDialUnselectedContentColor = PetText,
        selectorColor = PetBlue,
        containerColor = Color.White,
        periodSelectorBorderColor = PetBlue.copy(alpha = 0.4f),
        periodSelectorSelectedContainerColor = PetBlue,
        periodSelectorUnselectedContainerColor = PetSky.copy(alpha = 0.6f),
        periodSelectorSelectedContentColor = Color.White,
        periodSelectorUnselectedContentColor = PetBlue,
        timeSelectorSelectedContainerColor = PetSky,
        timeSelectorUnselectedContainerColor = PetBackground,
        timeSelectorSelectedContentColor = PetBlue,
        timeSelectorUnselectedContentColor = PetText
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(1.dp, PetBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "SELECCIONAR HORA",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Horario de comida",
                            style = MaterialTheme.typography.titleMedium,
                            color = PetText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = PetSky,
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                            Icon(
                                imageVector = if (useKeyboardInput) Icons.Filled.AccessTime else Icons.Filled.Keyboard,
                                contentDescription = if (useKeyboardInput) "Usar reloj" else "Escribir hora",
                                tint = PetBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (useKeyboardInput) {
                    TimeInput(state = pickerState, colors = pickerColors)
                } else {
                    TimePicker(state = pickerState, colors = pickerColors)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text("Cancelar", color = PetSecondaryText, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            onConfirm("%02d:%02d".format(pickerState.hour, pickerState.minute))
                        },
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text("Aceptar", fontWeight = FontWeight.Bold)
                    }
                }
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
    OutlinedButton(
        onClick = onBack,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(50.dp)
    ) {
        Text("Volver", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LearnScreen(
    modifier: Modifier = Modifier,
    state: LearnUiState,
    onGoHome: () -> Unit,
    onQuestionChange: (String) -> Unit,
    onSendQuestion: () -> Unit,
    onRetry: () -> Unit
) {
    var characterMode by rememberSaveable { mutableStateOf(true) }
    val messageListState = rememberLazyListState()
    val quickSuggestions = remember {
        listOf(
            "¿Qué alimentos son tóxicos para perros?",
            "¿Cuánta agua debe tomar mi mascota al día?",
            "¿Cada cuánto debo bañar y cepillar a mi perro?"
        )
    }

    LaunchedEffect(state.messages.size, state.isResponding) {
        if (state.messages.isNotEmpty()) messageListState.animateScrollToItem(state.messages.lastIndex)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, PetBorder),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = PetSky,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(onClick = onGoHome, modifier = Modifier.testTag("chatHomeButton")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver a Inicio",
                            tint = PetBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        shape = CircleShape,
                        color = PetLemon,
                        border = BorderStroke(1.5.dp, PetBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        PetDog(
                            Modifier.padding(4.dp),
                            if (state.isResponding) DogMood.Neutral else DogMood.Happy
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                    }
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Tutor PetMin",
                            style = MaterialTheme.typography.titleMedium,
                            color = PetText,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = PetMint
                        ) {
                            Text(
                                "IA",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        if (state.isResponding) "Escribiendo consejo…" else "Guía de cuidado responsable",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (characterMode) PetSky else PetBackground,
                    border = BorderStroke(1.dp, if (characterMode) PetBlue.copy(alpha = 0.35f) else PetBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { characterMode = !characterMode }
                        .testTag("chatCharacterMode")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.Pets,
                            contentDescription = null,
                            tint = PetBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (characterMode) "Historial" else "Tutor",
                            style = MaterialTheme.typography.labelMedium,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (characterMode) {
            AnimatedGoldenRetrieverBubble(Modifier.weight(1f), state)
        } else if (state.messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    title = "¿Qué quieres aprender hoy?",
                    description = "Pregúntame sobre alimentación, hidratación, higiene o juegos para tu perro o gato.",
                    illustration = R.drawable.pet_books
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = messageListState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(state.messages) { message ->
                    val fromUser = message.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (!fromUser) {
                            Surface(
                                shape = CircleShape,
                                color = PetLemon,
                                border = BorderStroke(1.dp, PetBorder),
                                modifier = Modifier.size(34.dp)
                            ) {
                                PetDog(Modifier.padding(3.dp), DogMood.Happy)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Surface(
                            modifier = Modifier.widthIn(max = 290.dp),
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (fromUser) 20.dp else 6.dp,
                                bottomEnd = if (fromUser) 6.dp else 20.dp
                            ),
                            color = if (fromUser) PetBlue else Color.White,
                            border = if (fromUser) null else BorderStroke(1.dp, PetBorder),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    if (fromUser) "Tú" else "Tutor PetMin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (fromUser) Color.White.copy(alpha = 0.85f) else PetBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    message.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (fromUser) Color.White else PetText
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.messages.isEmpty() && !state.isResponding && state.errorMessage == null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Preguntas sugeridas",
                    style = MaterialTheme.typography.labelMedium,
                    color = PetSecondaryText,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp)
                )
                quickSuggestions.forEach { suggestion ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onQuestionChange(suggestion)
                                onSendQuestion()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PetBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = PetBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                suggestion,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = PetSecondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.isResponding && !characterMode) {
            Surface(
                shape = CircleShape,
                color = PetSky,
                modifier = Modifier.padding(start = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(15.dp), color = PetBlue, strokeWidth = 2.dp)
                    Text(
                        "Tutor PetMin está preparando tu respuesta…",
                        style = MaterialTheme.typography.labelMedium,
                        color = PetBlue,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        state.errorMessage?.let { error ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        error,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    FilledTonalRetryButton(enabled = !state.isResponding, onClick = onRetry)
                }
            }
        }

        val canSend = !state.isResponding && state.question.isNotBlank()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, PetBorder),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicTextField(
                    value = state.question,
                    onValueChange = onQuestionChange,
                    enabled = !state.isResponding,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PetText),
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSend = { if (canSend) onSendQuestion() }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    maxLines = 3,
                    decorationBox = { innerTextField ->
                        if (state.question.isEmpty()) {
                            Text(
                                "Escribe tu duda sobre mascotas…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetSecondaryText
                            )
                        }
                        innerTextField()
                    }
                )
                Surface(
                    shape = CircleShape,
                    color = if (canSend) PetBlue else PetSky,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend, onClick = onSendQuestion)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isResponding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PetBlue,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Enviar",
                                tint = if (canSend) Color.White else PetSecondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledTonalRetryButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                tint = PetBlue,
                modifier = Modifier.size(15.dp)
            )
            Text(
                "Reintentar",
                style = MaterialTheme.typography.labelMedium,
                color = PetBlue,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AnimatedGoldenRetrieverBubble(modifier: Modifier, state: LearnUiState) {
    val animation = rememberInfiniteTransition(label = "golden-chat")
    val bob by animation.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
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
        state.isResponding -> "Analizando tu pregunta para darte el mejor consejo…"
        lastAssistantIndex >= 0 -> state.messages[lastAssistantIndex].content
        else -> "¡Hola! Soy tu tutor PetMin. Pregúntame cómo alimentar, hidratar o cuidar mejor a tu mascota."
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val compact = maxHeight < 270.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!compact) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PetSky.copy(alpha = 0.7f),
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .fillMaxHeight(0.88f)
                            .aspectRatio(1f)
                    ) {}
                    PetDog(
                        Modifier
                            .fillMaxHeight(0.95f)
                            .widthIn(max = 260.dp)
                            .aspectRatio(1f)
                            .offset(y = bob.dp),
                        if (state.isResponding) DogMood.Neutral else DogMood.Happy
                    )
                }
            }

            Surface(
                modifier = if (compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PetBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentQuestion?.let { question ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                modifier = Modifier.widthIn(max = 270.dp),
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = 4.dp
                                ),
                                color = PetSky
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        "Tu pregunta",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PetBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PetText,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 18.dp
                        ),
                        color = PetMint.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = PetBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Consejo del tutor",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PetBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    answer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(max = 185.dp)
                                        .verticalScroll(rememberScrollState()),
                                    style = MaterialTheme.typography.bodyMedium,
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
                                            Box(
                                                Modifier
                                                    .size(7.dp)
                                                    .background(PetBlue.copy(alpha = dotAlpha), CircleShape)
                                            )
                                        }
                                    }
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
    history: List<FeedingOccurrenceEntity>,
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
    GameAnswerSounds(state)
    LearnStoreSettings()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(40.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al chat", tint = PetBlue, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text("ZONA DE RETOS", style = MaterialTheme.typography.labelSmall, color = PetBlue, fontWeight = FontWeight.Bold)
                Text("Juego de preguntas", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
            }
            Surface(shape = CircleShape, color = PetLemon) {
                Text(
                    "${state.totalPoints} pts",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = PetText,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
    if (state.mission == null || state.mission.missionStatus == "COMPLETED") {
        Button(
            onClick = onNewQuiz,
            enabled = !state.isGeneratingQuiz && !state.missionSaving && !state.servoInProgress && !state.quizAnswerSaving && !testInProgress,
            shape = RoundedCornerShape(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("newFreeQuiz")
        ) {
            Icon(Icons.Filled.SportsEsports, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Nuevo reto libre", fontWeight = FontWeight.Bold)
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
            OutlinedButton(onClick = onQuizRestart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(50.dp)) {
                Text("Volver a intentarlo", fontWeight = FontWeight.Bold)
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
                OutlinedButton(onClick = onQuizRetrySave, enabled = !state.quizAnswerSaving && !testInProgress, shape = RoundedCornerShape(50.dp)) { Text("Reintentar guardar respuesta") }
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
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkMealOpening")
                            ) {
                                Text("Reconectar y solicitar apertura", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.mission == null && state.canCheckFreeOpening) {
                            OutlinedButton(
                                onClick = onCheckFreeOpening,
                                enabled = state.freeQuizPortionLevel != null && !state.servoInProgress && !testInProgress,
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkFreeQuizOpening")
                            ) {
                                Text("Solicitar apertura del reto libre", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(onClick = onBack, enabled = !state.servoInProgress && !state.missionSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50)) { Text("Volver a aprender", fontWeight = FontWeight.Bold) }
                    } else {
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
                        Text("Reto de la comida · ${
                            SimpleDateFormat("dd/MM hh:mm a", LocalConfiguration.current.locales[0]).format(
                                Date(mission.scheduledAtEpochMillis)
                            )}", style = MaterialTheme.typography.labelLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                        Text("Tu familia: ${state.completedMissions} retos · ${state.totalPoints} puntos", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    }
                    state.missionSaveError?.let {
                        FeedbackText(it, isError = true)
                        OutlinedButton(onClick = onQuizRetrySave, enabled = !state.missionSaving && !testInProgress, shape = RoundedCornerShape(50.dp)) { Text("Reintentar guardar respuesta") }
                    }
                    Surface(shape = CircleShape, color = PetSky, contentColor = PetText) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = PetBlue, modifier = Modifier.size(16.dp))
                            Text(quizQuestion.topic, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Volver al chat", fontWeight = FontWeight.Bold)
    }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showHistory = !showHistory },
        shape = RoundedCornerShape(50.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("gameHistoryToggle")
    ) {
        Text(if (showHistory) "Ocultar historial y progreso" else "Historial y progreso", fontWeight = FontWeight.Bold)
    }
    if (showHistory) GameHistorySection(history)
}

private val QuizBlue = Color(0xFF00658D)
private val QuizCorrect = Color(0xFF176747)

@Composable
private fun QuizCard(color: Color, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = color,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.6f)),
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
            Text("Pregunta $question de $total", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.Bold)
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
private fun GameHistorySection(history: List<FeedingOccurrenceEntity>) {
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
            val date = SimpleDateFormat("dd/MM · hh:mm a", LocalConfiguration.current.locales[0]).format(
                Date(mission.scheduledAtEpochMillis)
            )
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
        shape = RoundedCornerShape(24.dp),
        enabled = enabled,
        border = BorderStroke(1.5.dp, if (selected) accent else PetBorder),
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
                OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50.dp)) { Text("Reintentar") }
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, PetBlue.copy(alpha = 0.25f)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF5FC)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.dp, PetSky),
                        modifier = Modifier.size(64.dp)
                    ) {
                        PetDog(Modifier.padding(6.dp), DogMood.Happy)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(shape = CircleShape, color = Color.White) {
                            Text(
                                "FICHA DE MASCOTA",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(state.profile.name, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                        Text(
                            listOfNotNull(state.profile.species, state.profile.ageYears?.let { "$it años" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PetSecondaryText
                        )
                    }
                }
            }
        }
    }

    if (!state.isLoading && state.loadErrorMessage == null) {
        SectionHeading(if (state.profile == null) "Información de la mascota" else "Editar información")
        ContentCard(containerColor = PetLemon) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pídele ayuda a una persona adulta para guardar o cambiar estos datos.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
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
                        Text("Guardando...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(if (state.profile == null) "Guardar perfil" else "Guardar cambios", fontWeight = FontWeight.Bold)
                    }
                }
                if (state.profile != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = !state.isSaving && !state.isDeleting
                    ) {
                        Text("Eliminar perfil", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    SectionHeading("Aprendizaje")
    ContentCard(containerColor = PetMint) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(width = 96.dp, height = 84.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                    Image(painterResource(R.drawable.pet_books), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tus retos y puntos", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
                if (learnState.progressErrorMessage != null) FeedbackText(learnState.progressErrorMessage, isError = true)
                else if (learnState.progressLoading) Text("Cargando tu progreso…", color = PetSecondaryText)
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = CircleShape, color = Color.White) {
                            Text(
                                "${learnState.completedMissions} retos",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(shape = CircleShape, color = PetLemon) {
                            Text(
                                "${learnState.totalPoints} pts",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("Has completado ${learnState.completedMissions} retos y ganado ${learnState.totalPoints} puntos.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color.White,
            title = { Text("Eliminar perfil", fontWeight = FontWeight.Bold, color = PetText) },
            text = { Text("Se eliminará la información guardada de tu mascota en este dispositivo.", color = PetSecondaryText) },
            confirmButton = {
                Button(
                    enabled = !state.isDeleting,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    onClick = {
                        onDelete()
                        confirmDelete = false
                    }
                ) {
                    if (state.isDeleting) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    else Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar", color = PetSecondaryText, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun SectionHeading(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = CircleShape, color = PetSky) {
            Icon(Icons.Filled.Pets, null, Modifier.padding(7.dp).size(18.dp), tint = PetBlue)
        }
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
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
        color = if (isError) MaterialTheme.colorScheme.errorContainer else PetSky,
        border = BorderStroke(1.dp, if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.25f) else PetBlue.copy(alpha = 0.2f))
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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

private fun formatTime(timeMinutes: Int): String {
    val totalHours = (timeMinutes / 60) % 24
    val minute = timeMinutes % 60
    val period = if (totalHours < 12) "AM" else "PM"
    val hour12 = when (totalHours % 12) {
        0 -> 12
        else -> totalHours % 12
    }
    return "%02d:%02d %s".format(hour12, minute, period)
}

private fun formatTimeString12h(raw: String): String {
    val parts = raw.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return raw
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return raw
    return formatTime(hour * 60 + minute)
}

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
                Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    }
}