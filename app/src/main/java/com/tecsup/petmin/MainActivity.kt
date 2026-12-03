package com.tecsup.petmin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.input.ImeAction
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
import com.tecsup.petmin.activities.PetActivitiesSection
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
import com.tecsup.petmin.data.learn.LearnBankSelection
import com.tecsup.petmin.data.learn.LearnStoreRepository
import com.tecsup.petmin.data.ollama.DefaultOllamaChatRepository
import com.tecsup.petmin.data.ollama.SharedPreferencesQuizQuestionHistory
import com.tecsup.petmin.data.ollama.SmartPetMinChatApi
import com.tecsup.petmin.ui.auth.AuthenticationGate
import com.tecsup.petmin.ui.components.ChallengeAdvanceSelector
import com.tecsup.petmin.ui.components.DogMood
import com.tecsup.petmin.ui.components.FeedingNotificationSettings
import com.tecsup.petmin.ui.components.GameAnswerSounds
import com.tecsup.petmin.ui.components.LearnStoreSettings
import com.tecsup.petmin.ui.components.PetDog
import com.tecsup.petmin.ui.components.PetMinLogo
import com.tecsup.petmin.ui.components.PetMinWelcome
import com.tecsup.petmin.ui.components.VisualPortionPlate
import com.tecsup.petmin.ui.components.VisualPortionSelector
import com.tecsup.petmin.ui.maps.PetMapsHomeCard
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetCard
import com.tecsup.petmin.ui.theme.PetCyan
import com.tecsup.petmin.ui.theme.PetLemon
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.ui.theme.PetMint
import com.tecsup.petmin.ui.theme.PetPeach
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetSky
import com.tecsup.petmin.ui.theme.PetText
import com.tecsup.petmin.viewmodel.AutomaticFeedingUiState
import com.tecsup.petmin.viewmodel.AutomaticFeedingViewModel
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
import java.util.Calendar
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
    Learn("Aprender", Icons.Filled.AutoAwesome),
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
    var showQuickBubbleMenu by rememberSaveable { mutableStateOf(false) }
    var dueChallengeMeal by remember { mutableStateOf<ScheduledMeal?>(null) }
    BackHandler(enabled = showDispenserConfig) { showDispenserConfig = false }
    BackHandler(enabled = selected != PetTab.Home && !showDispenserConfig) { selected = PetTab.Home }

    val context = LocalContext.current.applicationContext
    val caregiverPrefs = remember(context) {
        context.getSharedPreferences("petmin_caregiver_prefs", Context.MODE_PRIVATE)
    }
    val caregiverKey = remember(accountEmail) { "caregiver_name_${accountEmail.trim().lowercase()}" }
    var caregiverName by remember(caregiverKey) {
        mutableStateOf(caregiverPrefs.getString(caregiverKey, "").orEmpty())
    }
    val saveCaregiverName: (String) -> Unit = { newName ->
        val cleaned = newName.trim()
        caregiverName = cleaned
        caregiverPrefs.edit().putString(caregiverKey, cleaned).apply()
    }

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
            baseUrl = { LearnStoreConfig.baseUrl(context) },
            selectedPackageIds = { LearnBankSelection.selectedPackageIds(context) }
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
            title = {
                Text(
                    if (caregiverName.isNotBlank()) "Cuenta de $caregiverName" else "Cuenta de la familia",
                    fontWeight = FontWeight.Bold,
                    color = PetText
                )
            },
            text = {
                Text(
                    "$accountEmail\n\nLos perfiles y horarios de esta cuenta se guardan en este dispositivo. Al cerrar sesión se ocultarán tus datos y se pausarán sus avisos locales.",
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

    if (showQuickBubbleMenu) {
        AlertDialog(
            onDismissRequest = { showQuickBubbleMenu = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color.White,
            icon = {
                Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Pets, contentDescription = null, tint = PetBlue)
                    }
                }
            },
            title = {
                Text("Acciones rápidas", fontWeight = FontWeight.ExtraBold, color = PetText)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showQuickBubbleMenu = false
                                selected = PetTab.Learn
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = PetSky
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PetBlue)
                            Column(Modifier.weight(1f)) {
                                Text("Consultar a Pet IA", fontWeight = FontWeight.Bold, color = PetText)
                                Text("Resuelve dudas de cuidado al instante", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showQuickBubbleMenu = false
                                selected = PetTab.Feeding
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = PetMint
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = QuizCorrect)
                            Column(Modifier.weight(1f)) {
                                Text("Registrar comida o paseo", fontWeight = FontWeight.Bold, color = PetText)
                                Text("Organiza los horarios de hoy", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showQuickBubbleMenu = false
                                val uri = Uri.parse("geo:0,0?q=${Uri.encode("veterinaria de emergencia 24 horas cerca de mi")}")
                                val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.google.android.apps.maps") }
                                runCatching { context.startActivity(mapIntent) }
                                    .onFailure {
                                        val fallback = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode("veterinaria de emergencia 24 horas cerca de mi")}")
                                        )
                                        runCatching { context.startActivity(fallback) }
                                    }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = PetPeach
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column(Modifier.weight(1f)) {
                                Text("Emergencia veterinaria", fontWeight = FontWeight.Bold, color = PetText)
                                Text("Buscar veterinarias cercanas en Maps", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickBubbleMenu = false }) {
                    Text("Cerrar", color = PetSecondaryText, fontWeight = FontWeight.Bold)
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

    val requestNotificationsAction: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val settingsIntent = FeedingNotificationAccess.notificationSettings(context).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(settingsIntent) }
                .onFailure { feedingViewModel.rescheduleReminders() }
        }
    }

    Scaffold(
        containerColor = PetBackground,
        topBar = {
            if (selected != PetTab.Learn || showDispenserConfig) {
                PetMinBrand(
                    onOpenDispenserConfig = { showDispenserConfig = true },
                    onOpenAccount = { showAccount = true }
                )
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
                    text = { Text("Reto disponible", fontWeight = FontWeight.Bold) },
                    shape = CircleShape,
                    containerColor = PetBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("dueChallengeFab")
                )
            } else if (!showDispenserConfig && selected != PetTab.Learn && selected != PetTab.Game) {
                FloatingActionButton(
                    onClick = { showQuickBubbleMenu = true },
                    shape = CircleShape,
                    containerColor = PetBlue,
                    contentColor = Color.White,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("quickAssistantBubbleFab")
                ) {
                    Icon(
                        Icons.Filled.Pets,
                        contentDescription = "Acciones rápidas de mascota",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
                shadowElevation = 8.dp
            ) {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    PetTab.entries.forEach { tab ->
                        val isSelected = selected == tab && !showDispenserConfig
                        val hasDueChallengeBadge = tab == PetTab.Game && dueChallengeMeal != null
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                selected = tab
                                showDispenserConfig = false
                            },
                            modifier = Modifier.testTag("tab${tab.name}"),
                            icon = {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(tab.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                                    if (hasDueChallengeBadge) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.error,
                                            border = BorderStroke(1.5.dp, Color.White),
                                            modifier = Modifier.size(9.dp)
                                        ) {}
                                    }
                                }
                            },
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
        val modalSheetOpen = feedingState.isPlanOpen || feedingState.isFormOpen
        val bottomInset = if (modalSheetOpen) {
            WindowInsets(bottom = padding.calculateBottomPadding())
        } else {
            WindowInsets.ime.union(WindowInsets(bottom = padding.calculateBottomPadding()))
        }
        ScreenContent(
            tab = selected,
            caregiverName = caregiverName,
            onSaveCaregiverName = saveCaregiverName,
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
            onRequestNotifications = requestNotificationsAction,
            learnState = learnState,
            learnViewModel = learnViewModel,
            learnStore = learnStore,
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
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = PetSky,
                border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(42.dp)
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
                    .size(width = 172.dp, height = 48.dp),
                horizontal = true
            )
            Surface(
                shape = CircleShape,
                color = PetSky,
                border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(42.dp)
            ) {
                IconButton(
                    onClick = onOpenDispenserConfig,
                    modifier = Modifier.testTag("dispenserSettings")
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Ajustes",
                        tint = PetBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenContent(
    tab: PetTab,
    caregiverName: String,
    onSaveCaregiverName: (String) -> Unit,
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
    learnStore: LearnStoreRepository,
    mqttMonitor: MqttViewModel,
    accountControls: MqttControlsState
) {
    val screenScrollState = rememberScrollState()
    LaunchedEffect(tab, showDispenserConfig) {
        screenScrollState.scrollTo(0)
    }
    LaunchedEffect(tab, showDispenserConfig, learnState.quizQuestionIndex, learnState.quizQuestions) {
        if (tab == PetTab.Game && !showDispenserConfig) {
            screenScrollState.scrollTo(0)
        }
    }

    if (!showDispenserConfig && tab == PetTab.Learn) {
        LearnScreen(
            modifier = modifier.padding(horizontal = 12.dp),
            state = learnState,
            onGoHome = { onNavigate(PetTab.Home) },
            onQuestionChange = learnViewModel::updateQuestion,
            onSendQuestion = learnViewModel::sendQuestion,
            onRetry = learnViewModel::retryLastQuestion
        )
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(screenScrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        if (showDispenserConfig) {
            SettingsScreen(
                mqttMonitor = mqttMonitor,
                automaticState = automaticState,
                onSyncAutomatic = onSyncAutomatic,
                mealBusy = learnState.missionSaving || learnState.servoInProgress,
                onTestOpen = { portionLevel ->
                    val current = learnViewModel.uiState.value
                    mqttMonitor.openDispenserForTest(
                        authorizedByAdult = true,
                        mealBusy = current.missionSaving || current.servoInProgress,
                        portionLevel = portionLevel
                    )
                },
                onRequestNotifications = onRequestNotifications,
                onRefreshReminders = feedingViewModel::rescheduleReminders,
                learnStore = learnStore,
                onBack = onCloseDispenserConfig
            )
        } else when (tab) {
            PetTab.Home -> HomeScreen(
                caregiverName = caregiverName,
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
                    profileState = profileState,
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
                caregiverName = caregiverName,
                onSaveCaregiverName = onSaveCaregiverName,
                state = profileState,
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
    caregiverName: String,
    onNavigate: (PetTab) -> Unit,
    onOpenDispenserConfig: () -> Unit,
    profileState: PetProfileUiState,
    feedingState: FeedingUiState,
    learnState: LearnUiState,
    automaticState: AutomaticFeedingUiState
) {
    val pet = profileState.profile
    val needsProfileSetup = !profileState.isLoading && (caregiverName.isBlank() || pet == null)
    val greetingPrefix = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Buenos días"
            in 12..18 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
    val activeSchedulesCount = feedingState.schedules.count { it.isActive }

    // 1. Header de bienvenida personalizado y profesional M3
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (needsProfileSetup) Modifier.clickable { onNavigate(PetTab.Profile) } else Modifier)
            .testTag("homeWelcomeCard"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
                color = PetSky,
                border = BorderStroke(1.5.dp, PetBlue.copy(alpha = 0.2f)),
                modifier = Modifier.size(62.dp)
            ) {
                PetDog(Modifier.padding(6.dp), DogMood.Happy)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (caregiverName.isNotBlank()) "$greetingPrefix, $caregiverName" else "$greetingPrefix, cuidador",
                    style = MaterialTheme.typography.titleLarge,
                    color = PetText,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profileState.isLoading) {
                    Text(
                        "Cargando perfil de tu mascota…",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText
                    )
                } else if (pet != null) {
                    val petMeta = listOfNotNull(pet.species, pet.ageYears?.let { "$it años" }).joinToString(" · ")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = CircleShape, color = PetMint) {
                            Text(
                                pet.name,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (petMeta.isNotBlank()) {
                            Text(
                                petMeta,
                                style = MaterialTheme.typography.bodySmall,
                                color = PetSecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        if (caregiverName.isBlank()) "Toca aquí para registrar tu nombre"
                        else "$activeSchedulesCount ${if (activeSchedulesCount == 1) "rutina activa" else "rutinas activas"} hoy",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        "Toca aquí para agregar tu nombre y los datos de tu mascota.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (needsProfileSetup) {
                Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Completar perfil",
                            tint = PetBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // 2. Tarjeta principal: Próxima comida
    val now = System.currentTimeMillis()
    val nextMeal = feedingState.schedules.filter { it.isActive }.mapNotNull { schedule ->
        runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull()
    }.minByOrNull { it.second.scheduledAtEpochMillis }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigate(PetTab.Feeding) }
            .testTag("homeNextMeal"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.2f)),
        colors = CardDefaults.cardColors(containerColor = PetSky),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = Color.White) {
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
                    nextMeal?.first?.let { upcomingSchedule ->
                        Surface(shape = CircleShape, color = PetMint) {
                            Text(
                                "Reto ${upcomingSchedule.notificationLeadMinutes} min antes",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = QuizCorrect,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ver comidas",
                            tint = PetBlue,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (feedingState.isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text("Cargando horarios…", style = MaterialTheme.typography.bodyMedium, color = PetText)
                }
            } else if (feedingState.loadErrorMessage != null) {
                Text(
                    "No se pudieron consultar los horarios.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (nextMeal == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Sin comida programada",
                            style = MaterialTheme.typography.titleMedium,
                            color = PetText,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Organiza el plan diario de alimentación en la pestaña Comidas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PetSecondaryText
                        )
                    }
                    Image(
                        painterResource(R.drawable.pet_food_bowl),
                        contentDescription = null,
                        modifier = Modifier.size(50.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            } else {
                val (schedule, occurrence) = nextMeal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        VisualPortionPlate(schedule.portionLevel, Modifier.size(58.dp))
                    } else {
                        Image(
                            painterResource(R.drawable.pet_food_bowl),
                            contentDescription = null,
                            modifier = Modifier.size(52.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }

    // 3. Sección Pet Maps
    SectionHeading("Pet Maps")

    PetMapsHomeCard()

    // 4. Panel consolidado M3: Progreso + Recomendaciones dinámicas cada 5s
    SectionHeading("Cuidado y progreso")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(PetTab.Game) }
                    .padding(16.dp)
                    .testTag("homeProgressCard"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = PetLemon.copy(alpha = 0.7f), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = PetBlue, modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Progreso de retos", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            learnState.progressErrorMessage != null -> "No se pudo cargar el avance."
                            learnState.progressLoading -> "Consultando retos…"
                            else -> "${learnState.completedMissions} retos completados · ${learnState.totalPoints} puntos"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (learnState.progressErrorMessage != null) MaterialTheme.colorScheme.error else PetSecondaryText
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PetSecondaryText, modifier = Modifier.size(18.dp))
            }

            HorizontalDivider(color = PetBorder.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))

            DailyPetCareTipsRow(onOpenActivities = { onNavigate(PetTab.Feeding) })
        }
    }
}

private data class PetCareTip(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val badgeColor: Color
)

@Composable
private fun DailyPetCareTipsRow(onOpenActivities: () -> Unit) {
    val tips = remember {
        listOf(
            PetCareTip(
                "Hora de pasear",
                "Sácalo a caminar 20 a 30 minutos para liberar energía y explorar.",
                Icons.Filled.DirectionsWalk,
                PetMint
            ),
            PetCareTip(
                "Baño y cepillado",
                "Cepilla su pelaje hoy y revisa que sus orejas y patitas estén limpias.",
                Icons.Filled.Spa,
                PetSky
            ),
            PetCareTip(
                "Agua fresca siempre",
                "Cambia el agua de su bebedero y lávalo para evitar bacterias.",
                Icons.Filled.WaterDrop,
                PetSky
            ),
            PetCareTip(
                "Juego e interacción",
                "Dedícale 15 minutos de juego con su pelota o mordedor favorito.",
                Icons.Filled.Pets,
                PetLemon
            ),
            PetCareTip(
                "Limpieza de platos",
                "Lava su comedero después de comer para cuidar su digestión.",
                Icons.Filled.CleaningServices,
                PetPeach
            )
        )
    }
    var currentIndex by remember { mutableStateOf(tips.indices.random()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            if (tips.size > 1) {
                var next: Int
                do {
                    next = tips.indices.random()
                } while (next == currentIndex)
                currentIndex = next
            }
        }
    }

    val currentTip = tips[currentIndex]

    AnimatedContent(
        targetState = currentTip,
        transitionSpec = {
            fadeIn(animationSpec = tween(350)) togetherWith fadeOut(animationSpec = tween(250))
        },
        label = "petCareTipAnimation"
    ) { tip ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    currentIndex = (currentIndex + 1) % tips.size
                }
                .padding(16.dp)
                .testTag("homeCareTipCard"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tip.badgeColor.copy(alpha = 0.85f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(tip.icon, contentDescription = null, tint = PetBlue, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        tip.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PetText,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(shape = CircleShape, color = PetSky) {
                        Text(
                            "Tip ${currentIndex + 1}/${tips.size}",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    tip.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tips.indices.forEach { index ->
                        val dotWidth by animateDpAsState(
                            targetValue = if (index == currentIndex) 16.dp else 6.dp,
                            label = "tipDotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(if (index == currentIndex) PetBlue else PetBorder)
                        )
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = PetBackground,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenActivities)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Ver actividades",
                        tint = PetBlue,
                        modifier = Modifier.size(16.dp)
                    )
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

    // Encabezado compacto M3
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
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
            Surface(shape = RoundedCornerShape(14.dp), color = PetMint, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null, tint = PetBlue, modifier = Modifier.size(24.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Horarios de comida", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
                Text("Cada comida incluye un reto educativo previo.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
            Surface(
                shape = CircleShape,
                color = if (automaticState.confirmed) PetMint else PetPeach
            ) {
                Text(
                    if (automaticState.confirmed) "Activo" else "Pendiente",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (automaticState.confirmed) QuizCorrect else PetBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    (state.loadErrorMessage ?: state.historyErrorMessage)?.let { message ->
        FeedbackText(message, isError = true)
        OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reintentar carga", fontWeight = FontWeight.Bold)
        }
    }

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
    val completedToday = dailyMeals.count { meal ->
        state.missionHistory.any {
            it.occurrenceId == FeedingOccurrenceEntity.idFor(meal.schedule.id, meal.scheduledAtEpochMillis) &&
                    it.missionStatus == "COMPLETED"
        }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            FeedingCalendarPlanner.formatDate(state.selectedDateEpochDay).replaceFirstChar { it.uppercase() },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = PetText,
            fontWeight = FontWeight.ExtraBold
        )
        Surface(shape = CircleShape, color = PetSky) {
            Text(
                if (dailySummary.hasVisualPortions) "${dailyMeals.size} comidas · A ojo"
                else "${dailyMeals.size} comidas · ${dailySummary.activeScheduledGrams} g",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = PetBlue,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (dailyMeals.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Avance de retos del día",
                        style = MaterialTheme.typography.labelMedium,
                        color = PetText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "$completedToday de ${dailyMeals.size} completados",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { completedToday.toFloat() / dailyMeals.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = QuizCorrect,
                    trackColor = PetSky
                )
            }
        }
    }

    OutlinedButton(
        onClick = { showAdultControls = !showAdultControls },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (showAdultControls) PetSky else Color.White,
            contentColor = PetBlue
        )
    ) {
        Text(
            if (showAdultControls) "Ocultar opciones de edición" else "Gestionar horarios (Adultos)",
            fontWeight = FontWeight.Bold
        )
    }

    if (showAdultControls) {
        ContentCard(containerColor = Color.White) {
            Text("Administración de rutinas", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.Bold)
            Text("Configura las horas y porciones con supervisión adulta.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            Button(
                onClick = onNewSchedule,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("newFeedingFab"),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Programar comida", fontWeight = FontWeight.Bold)
            }
            if (automaticState.canSync) {
                OutlinedButton(
                    onClick = onSyncAutomatic,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sincronizar horarios", fontWeight = FontWeight.Bold)
                }
            }
            if (lastAutoAt != null) {
                val at = SimpleDateFormat("dd/MM hh:mm a", LocalConfiguration.current.locales[0]).format(Date(lastAutoAt * 1000))
                Text(
                    "Último registro ($at): " + when (lastAutoStatus) {
                        "applied" -> "comida servida."
                        "skipped" -> "comida omitida."
                        else -> "pendiente de confirmación."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
            FeedingNotificationSettings(onRequestNotifications, onRefresh = onRefreshReminders)
        }
    }

    if (state.isLoading) {
        LoadingStateCard("Consultando horarios de alimentación…")
    } else if (dailyMeals.isEmpty() && state.loadErrorMessage == null) {
        EmptyStateCard(
            title = "Sin comidas este día",
            description = "No hay horarios programados para esta fecha.",
            illustration = R.drawable.pet_food_bowl
        )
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

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = PetBorder.copy(alpha = 0.7f)
    )
    PetActivitiesSection(selectedDateEpochDay = state.selectedDateEpochDay)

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
            onPortionChange = onPortionChange,
            onAdvanceChange = onAdvanceChange,
            onWeekdayToggle = onWeekdayToggle,
            onDraftDate = onDraftDate,
            onEndDate = onEndDate,
            onOneTimeChange = onOneTimeChange,
            onDraftActiveChange = onDraftActiveChange,
            onSave = onSave,
            onCancel = onCancel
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
                        Modifier.weight(1f).height(52.dp).clickable { onSelectDate(cell.epochDay) }.semantics { contentDescription = spokenDate; this.selected = selected }.padding(vertical = 2.dp),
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
        HorizontalDivider(color = PetBorder.copy(alpha = 0.5f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(PetCyan))
                Text("Comida activa", style = MaterialTheme.typography.labelSmall, color = PetSecondaryText)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(PetBorder))
                Text("Pausada", style = MaterialTheme.typography.labelSmall, color = PetSecondaryText)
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
    val isCompleted = mission?.missionStatus == "COMPLETED"
    ContentCard(containerColor = if (isCompleted) PetMint.copy(alpha = 0.28f) else Color.White) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(88.dp)
                    .background(if (isCompleted) QuizCorrect else if (schedule.isActive) PetBlue else PetBorder, RoundedCornerShape(50))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = PetSky) {
                        Text(
                            formatTime(schedule.timeMinutes),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (schedule.isActive) PetMint else PetBackground
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isCompleted) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = QuizCorrect, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                when {
                                    !schedule.isActive -> "Pausada"
                                    isCompleted -> "Completada"
                                    else -> "Activa"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (schedule.isActive) QuizCorrect else PetSecondaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                        "COMPLETED" -> "Reto completado · ${mission.pointsAwarded} puntos"
                        "IN_PROGRESS" -> "Reto en progreso"
                        else -> "Reto disponible"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCompleted) QuizCorrect else PetBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (schedule.portionLevel != null) {
                VisualPortionPlate(schedule.portionLevel, Modifier.size(58.dp))
            } else {
                Image(painterResource(R.drawable.pet_food_bowl), contentDescription = null, modifier = Modifier.size(52.dp), contentScale = ContentScale.Fit)
            }
        }
        if (showAdultControls) {
            HorizontalDivider(color = PetBorder.copy(alpha = 0.7f))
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

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text("PROGRAMACIÓN", style = MaterialTheme.typography.labelSmall, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text(if (state.editingId == null) "Nueva comida" else "Editar comida", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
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
                if (state.portionLevel == null && state.amountGrams.isNotBlank()) Text("Registro anterior: ${state.amountGrams} g. Elige una porción para actualizarlo.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (state.draftIsActive) "Rutina activa" else "Rutina pausada", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Switch(checked = state.draftIsActive, onCheckedChange = onDraftActiveChange)
                }
                ChallengeAdvanceSelector(state.notificationLeadMinutes, onAdvanceChange)
                state.errorMessage?.let { FeedbackText(it, isError = true) }
                state.noticeMessage?.let { FeedbackText(it) }
                Spacer(Modifier.height(4.dp))
            }

            HorizontalDivider(color = PetBorder.copy(alpha = 0.8f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PetBackground)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(50.dp)
                ) { Text("Cancelar", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1.4f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
                ) {
                    Text(if (state.isSaving) "Guardando…" else if (state.editingId == null) "Guardar comida" else "Guardar cambios", fontWeight = FontWeight.Bold)
                }
            }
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text("ALIMENTACIÓN", style = MaterialTheme.typography.labelSmall, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text("Plan de alimentación", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                    Text("Organiza las comidas diarias de tu mascota.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                }

                when (state.planMode) {
                    FeedingPlanMode.CHOOSE_COUNT -> {
                        ContentCard(containerColor = Color.White) {
                            Text("¿Cuántas comidas quieres programar al día?", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                            Text("Puedes añadir o quitar comidas después.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { onCount(2) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { Text("2 comidas", fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = { onCount(3) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { Text("3 comidas", fontWeight = FontWeight.Bold) }
                            }
                            Button(onClick = onCustomize, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Personalizar", fontWeight = FontWeight.Bold) }
                        }
                    }
                    FeedingPlanMode.EXISTING -> {
                        ContentCard(containerColor = Color.White) {
                            Text("Tu plan actual", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                            state.schedules.sortedBy { it.timeMinutes }.forEach { schedule ->
                                Text("${formatTime(schedule.timeMinutes)} · ${schedule.name} · ${VisualPortion.description(schedule.amountGrams, schedule.portionLevel)} · ${if (schedule.isActive) "Activa" else "Pausada"}", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                            }
                            Button(onClick = onAddExisting, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50.dp), colors = ButtonDefaults.buttonColors(containerColor = PetBlue)) { Text("Añadir otra comida", fontWeight = FontWeight.Bold) }
                            OutlinedButton(onClick = onEditPlan, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(16.dp)) { Text("Editar plan", fontWeight = FontWeight.Bold) }
                        }
                    }
                    FeedingPlanMode.EDIT -> {
                        Text("${state.planMeals.size} ${if (state.planMeals.size == 1) "comida" else "comidas"} en este plan", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                        state.planMeals.forEachIndexed { index, draft ->
                            key(draft.draftId) {
                                PlanMealEditorCard(
                                    index = index,
                                    draft = draft,
                                    selectedDate = state.selectedDateEpochDay,
                                    onChange = { transform -> onMealChange(draft.draftId, transform) },
                                    onRemove = { onRemoveMeal(draft.draftId) },
                                    canRemove = state.planMeals.size > 1
                                )
                            }
                        }
                        OutlinedButton(onClick = onAddMeal, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Añadir otra comida", fontWeight = FontWeight.Bold)
                        }
                        state.planErrorMessage?.let { FeedbackText(it, isError = true) }
                        state.planNoticeMessage?.let { FeedbackText(it) }
                    }
                    null -> Unit
                }
                Spacer(Modifier.height(6.dp))
            }

            HorizontalDivider(color = PetBorder.copy(alpha = 0.8f))
            if (state.planMode == FeedingPlanMode.EDIT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PetBackground)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(50.dp)
                    ) { Text("Cancelar", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = onSave,
                        enabled = !state.isPlanSaving,
                        modifier = Modifier.weight(1.4f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
                    ) {
                        if (state.isPlanSaving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Guardar plan", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PetBackground)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50.dp)
                    ) { Text("Cerrar", fontWeight = FontWeight.Bold) }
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
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(shape = CircleShape, color = PetSky) {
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
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp),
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
private fun SettingsScreen(
    mqttMonitor: MqttViewModel,
    automaticState: AutomaticFeedingUiState,
    onSyncAutomatic: () -> Unit,
    mealBusy: Boolean,
    onTestOpen: (Int) -> Unit,
    onRequestNotifications: () -> Unit,
    onRefreshReminders: () -> Unit,
    learnStore: LearnStoreRepository,
    onBack: () -> Unit
) {
    val controls by mqttMonitor.controls.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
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
            Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(40.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = PetBlue, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Ajustes", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
                Text("Conecta PetMin Learn, gestiona avisos y sincroniza tu dispensador.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
            Surface(shape = RoundedCornerShape(14.dp), color = PetSky, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = PetBlue, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    SectionHeading("Conexión educativa")
    LearnStoreSettings(learnStore)

    SectionHeading("Avisos y recordatorios")
    ContentCard(containerColor = Color.White) {
        Text(
            "Notificaciones de comida",
            style = MaterialTheme.typography.titleMedium,
            color = PetText,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Activa los avisos para recibir alertas cuando llegue la hora de cada reto y comida.",
            style = MaterialTheme.typography.bodySmall,
            color = PetSecondaryText
        )
        FeedingNotificationSettings(
            onRequestNotifications = onRequestNotifications,
            onRefresh = onRefreshReminders
        )
    }

    SectionHeading("Dispensador")
    ContentCard(containerColor = Color.White) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Sincronización de horarios",
                    style = MaterialTheme.typography.titleMedium,
                    color = PetText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (automaticState.confirmed) "Los horarios están actualizados y listos."
                    else "Sincroniza para actualizar los horarios programados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }
            Surface(
                shape = CircleShape,
                color = if (automaticState.confirmed) PetMint else PetPeach
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (automaticState.confirmed) Color(0xFF16A34A) else Color(0xFFD97706))
                    )
                    Text(
                        if (automaticState.confirmed) "Sincronizado" else "Pendiente",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (automaticState.canSync) {
            Button(
                onClick = onSyncAutomatic,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sincronizar horarios", fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = { onTestOpen(1) },
            enabled = !mealBusy && !controls.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(50.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
        ) {
            Text(
                if (controls.testInProgress) "Probando apertura…" else "Probar dispensador",
                fontWeight = FontWeight.Bold,
                color = PetBlue
            )
        }
    }

    OutlinedButton(
        onClick = onBack,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(50.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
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
    var characterMode by rememberSaveable { mutableStateOf(false) }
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
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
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
                        color = PetSky,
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
                            "Pet IA",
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
                                if (state.messages.isEmpty()) "Asistente" else "${state.messages.size} msgs",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        if (state.isResponding) "Escribiendo respuesta…" else "Consultas de cuidado responsable",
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
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
                            if (characterMode) "Chat" else "Guía",
                            style = MaterialTheme.typography.labelMedium,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (characterMode) {
            AnimatedPetIaBubble(Modifier.weight(1f), state)
        } else if (state.messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    title = "Hola, soy Pet IA",
                    description = "Pregúntame sobre alimentación, hidratación, higiene o juegos para cuidar mejor a tu mascota.",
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
                                color = PetSky,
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
                                    if (fromUser) "Tú" else "Pet IA",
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
                        "Pet IA está preparando tu respuesta…",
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (canSend) onSendQuestion() }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    maxLines = 3,
                    decorationBox = { innerTextField ->
                        if (state.question.isEmpty()) {
                            Text(
                                "Escribe tu pregunta para Pet IA…",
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
private fun AnimatedPetIaBubble(modifier: Modifier, state: LearnUiState) {
    val animation = rememberInfiniteTransition(label = "petia-chat")
    val bob by animation.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(1800), repeatMode = RepeatMode.Reverse),
        label = "petia-bob"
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
        else -> "¡Hola! Soy Pet IA. Pregúntame cómo alimentar, hidratar o cuidar mejor a tu mascota."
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
                            .fillMaxHeight(0.86f)
                            .aspectRatio(1f)
                    ) {}
                    PetDog(
                        Modifier
                            .fillMaxHeight(0.92f)
                            .widthIn(max = 240.dp)
                            .aspectRatio(1f)
                            .offset(y = bob.dp),
                        if (state.isResponding) DogMood.Neutral else DogMood.Happy
                    )
                }
            }

            Surface(
                modifier = if (compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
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
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = PetBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Respuesta de Pet IA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PetBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                answer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 185.dp)
                                    .verticalScroll(rememberScrollState()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetText
                            )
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
    profileState: PetProfileUiState,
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
    var showSecondGame by remember { mutableStateOf(false) }
    GameAnswerSounds(state)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = PetSky, modifier = Modifier.size(36.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Pet IA", tint = PetBlue, modifier = Modifier.size(18.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text("ZONA DE RETOS", style = MaterialTheme.typography.labelSmall, color = PetBlue, fontWeight = FontWeight.Bold)
                Text("Cuestionario de cuidado", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.ExtraBold)
            }
            Surface(shape = CircleShape, color = PetLemon) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = PetBlue, modifier = Modifier.size(13.dp))
                    Text(
                        "${state.completedMissions} · ${state.totalPoints} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetText,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (state.mission == null || state.mission.missionStatus == "COMPLETED") {
                Surface(
                    shape = CircleShape,
                    color = if (!state.isGeneratingQuiz && !state.missionSaving && !state.servoInProgress && !state.quizAnswerSaving && !testInProgress) PetBlue else PetSky,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            enabled = !state.isGeneratingQuiz && !state.missionSaving && !state.servoInProgress && !state.quizAnswerSaving && !testInProgress,
                            onClick = onNewQuiz
                        )
                        .testTag("newFreeQuiz")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Nuevo", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (testInProgress) FeedbackText("Hay una prueba en curso en Ajustes. Espera a que termine antes de continuar.")

    when {
        state.isGeneratingQuiz -> LoadingStateCard("Preparando cinco preguntas para tu reto…")
        state.quizGenerationError != null -> ContentCard(containerColor = PetPeach) {
            FeedbackText(state.quizGenerationError, isError = true)
            OutlinedButton(onClick = onQuizRestart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(50.dp)) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Volver a intentarlo", fontWeight = FontWeight.Bold)
            }
        }
        state.quizQuestions.isEmpty() -> EmptyStateCard(
            title = "Sin preguntas disponibles",
            description = "Vuelve al chat con Pet IA o toca Nuevo para generar un reto.",
            illustration = R.drawable.pet_books
        )
        else -> {
            val questions = state.quizQuestions
            val quizQuestionIndex = state.quizQuestionIndex.coerceIn(questions.indices)
            val quizQuestion = questions[quizQuestionIndex]
            val quizPassed = quizQuestionIndex == questions.lastIndex && state.quizAnswered && state.quizCorrect == true
            val quizFinished = quizPassed && (state.mission == null || state.mission.missionStatus == "COMPLETED")

            QuizProgressCard(quizQuestionIndex + 1, questions.size, state.quizCorrect)

            state.quizNotice?.let { FeedbackText(it) }
            if (state.quizAnswerSaving) LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = PetBlue)
            state.quizAnswerError?.let {
                FeedbackText(it, isError = true)
                OutlinedButton(onClick = onQuizRetrySave, enabled = !state.quizAnswerSaving && !testInProgress, shape = RoundedCornerShape(50.dp)) {
                    Text("Reintentar guardar respuesta", fontWeight = FontWeight.Bold)
                }
            }

            if (quizPassed) {
                QuizCard(PetMint) {
                    if (quizFinished) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = CircleShape, color = QuizCorrect, modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                            Text(
                                if (state.mission != null) "¡Misión completada!" else "¡Reto superado!",
                                style = MaterialTheme.typography.titleLarge,
                                color = PetText,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            if (state.mission != null) "Ganaste 10 puntos educativos. Puedes confirmar la apertura de esta comida."
                            else "Lograste ${state.quizScore} de ${questions.size} respuestas correctas.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PetText
                        )
                        state.missionSaveError?.let { FeedbackText(it, isError = true) }
                        if (state.servoInProgress) LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = PetBlue)
                        state.servoNotice?.let { FeedbackText(it) }
                        if (state.canCheckMealOpening) {
                            Button(
                                onClick = onCheckMealOpening,
                                enabled = !state.servoInProgress && !state.missionSaving && !testInProgress,
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkMealOpening")
                            ) {
                                Text("Solicitar apertura de comida", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.mission == null && state.canCheckFreeOpening) {
                            CompactFreePortionSelector(
                                selectedLevel = state.freeQuizPortionLevel,
                                enabled = !state.servoInProgress && !testInProgress,
                                onSelect = onFreeQuizPortionChange
                            )
                            Button(
                                onClick = onCheckFreeOpening,
                                enabled = state.freeQuizPortionLevel != null && !state.servoInProgress && !testInProgress,
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("checkFreeQuizOpening")
                            ) {
                                Text("Solicitar apertura del reto libre", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(onClick = onBack, enabled = !state.servoInProgress && !state.missionSaving, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50.dp)) {
                            Text("Volver a Pet IA", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        if (state.missionSaveError != null) {
                            FeedbackText(state.missionSaveError, isError = true)
                            OutlinedButton(onClick = onQuizRetrySave, enabled = !testInProgress, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50.dp)) {
                                Text("Reintentar guardar la misión", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text("Guardando el resultado de la misión…", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                            }
                        }
                    }
                }
            } else {
                QuizCard(Color.White) {
                    state.mission?.let { mission ->
                        Text(
                            "Reto de la comida · ${
                                SimpleDateFormat("dd/MM hh:mm a", LocalConfiguration.current.locales[0]).format(
                                    Date(mission.scheduledAtEpochMillis)
                                )
                            }",
                            style = MaterialTheme.typography.labelLarge,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Tu familia: ${state.completedMissions} retos · ${state.totalPoints} puntos", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                    }
                    state.missionSaveError?.let {
                        FeedbackText(it, isError = true)
                        OutlinedButton(onClick = onQuizRetrySave, enabled = !state.missionSaving && !testInProgress, shape = RoundedCornerShape(50.dp)) {
                            Text("Reintentar guardar respuesta", fontWeight = FontWeight.Bold)
                        }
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
                    Text(quizQuestion.prompt, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                    if (quizQuestion.source?.learnAttemptId != null && state.quizAnswered) {
                        Text("Guardada en tu cuenta", style = MaterialTheme.typography.labelMedium, color = PetSecondaryText)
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
                    enter = fadeIn(animationSpec = tween(250)) + scaleIn(animationSpec = tween(250)),
                    exit = fadeOut(animationSpec = tween(200)) + shrinkVertically(animationSpec = tween(200))
                ) {
                    val correct = state.quizCorrect == true
                    QuizCard(if (correct) PetMint else PetPeach) {
                        Surface(
                            shape = CircleShape,
                            color = if (correct) QuizCorrect else MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ) {
                            Text(
                                if (correct) "¡Respuesta correcta!" else "Inténtalo de nuevo",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, contentColor = PetText) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = QuizBlue)
                                Text(quizQuestion.explanation, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (correct && state.missionSaveError == null) {
                            Text(
                                if (state.missionSaving) "Guardando tu respuesta…" else "Cargando siguiente pregunta…",
                                style = MaterialTheme.typography.bodySmall,
                                color = PetSecondaryText
                            )
                        } else if (state.quizCorrect == false) {
                            QuizAction("Intentar de nuevo", onQuizRetry, icon = Icons.Filled.Refresh)
                        }
                    }
                }

                if (state.mission == null) {
                    CompactFreePortionSelector(
                        selectedLevel = state.freeQuizPortionLevel,
                        enabled = !state.servoInProgress && !testInProgress,
                        onSelect = onFreeQuizPortionChange
                    )
                }
            }
        }
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = PetBorder.copy(alpha = 0.7f)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showSecondGame = !showSecondGame },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.25f)),
        colors = CardDefaults.cardColors(containerColor = PetSky.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = PetBlue,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "(2° Juego)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PetText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (showSecondGame) "Ocultar simulador de plato ideal" else "Toca para abrir el segundo juego",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText
                    )
                }
            }
            Icon(
                imageVector = if (showSecondGame) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = PetBlue
            )
        }
    }

    AnimatedVisibility(
        visible = showSecondGame,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IdealBowlSimulatorSection(
                profileState = profileState,
                onSelectSuggestedPortion = { level ->
                    if (state.mission == null && !state.servoInProgress && !testInProgress) {
                        onFreeQuizPortionChange(level)
                    }
                }
            )
        }
    }

    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Volver a Pet IA", fontWeight = FontWeight.Bold)
    }
}

private data class BowlIngredient(
    val id: String,
    val name: String,
    val subtitle: String,
    val grams: Int,
    val isWater: Boolean = false,
    val isToxic: Boolean = false,
    val feedback: String
)

@Composable
private fun IdealBowlSimulatorSection(
    profileState: PetProfileUiState,
    onSelectSuggestedPortion: (Int) -> Unit
) {
    val pet = profileState.profile
    val petName = pet?.name?.takeIf { it.isNotBlank() } ?: "tu mascota"
    val isCat = pet?.species?.contains("gato", ignoreCase = true) == true
    val ageYears = pet?.ageYears

    val (targetGrams, portionHint, suggestedLevel) = remember(isCat, ageYears) {
        when {
            isCat && (ageYears != null && ageYears < 1) -> Triple(45, "Gatito · Ración ligera", 1)
            isCat -> Triple(65, "Gato adulto · Ración equilibrada", 1)
            ageYears != null && ageYears < 1 -> Triple(90, "Cachorro · Energía en crecimiento", 2)
            ageYears != null && ageYears >= 8 -> Triple(100, "Perro senior · Digestión suave", 2)
            else -> Triple(120, "Perro adulto · Ración estándar", 2)
        }
    }

    val ingredients = remember {
        listOf(
            BowlIngredient(
                id = "kibble_50",
                name = "Croquetas +50 g",
                subtitle = "Alimento balanceado",
                grams = 50,
                feedback = "Excelente base nutritiva con proteínas y vitaminas."
            ),
            BowlIngredient(
                id = "kibble_25",
                name = "Croquetas +25 g",
                subtitle = "Ajuste fino de ración",
                grams = 25,
                feedback = "Ideal para completar los gramos exactos sin sobrealimentar."
            ),
            BowlIngredient(
                id = "snack_15",
                name = "Premio natural +15 g",
                subtitle = "Zanahoria o manzana",
                grams = 15,
                feedback = "Snack saludable rico en fibra y bajo en calorías."
            ),
            BowlIngredient(
                id = "water",
                name = "Agua fresca",
                subtitle = "Bebedero limpio",
                grams = 0,
                isWater = true,
                feedback = "¡Muy bien! El agua limpia siempre debe acompañar su comida."
            ),
            BowlIngredient(
                id = "chocolate",
                name = "Chocolate",
                subtitle = "Dulce casero",
                grams = 0,
                isToxic = true,
                feedback = "¡Peligro! El chocolate contiene teobromina, muy tóxica para perros y gatos."
            ),
            BowlIngredient(
                id = "onion",
                name = "Cebolla o ajo",
                subtitle = "Condimento de cocina",
                grams = 0,
                isToxic = true,
                feedback = "¡Cuidado! La cebolla y el ajo dañan sus glóbulos rojos y causan anemia."
            ),
            BowlIngredient(
                id = "bones",
                name = "Huesos cocidos",
                subtitle = "Sobras de pollo",
                grams = 0,
                isToxic = true,
                feedback = "¡Riesgo! Los huesos cocidos se astillan y pueden lastimar su garganta o estómago."
            ),
            BowlIngredient(
                id = "leftovers",
                name = "Comida salada",
                subtitle = "Frituras o salsas",
                grams = 0,
                isToxic = true,
                feedback = "El exceso de sal, grasa y condimentos provoca malestar digestivo."
            )
        )
    }

    var currentGrams by remember(targetGrams) { mutableStateOf(0) }
    var hasWater by remember(targetGrams) { mutableStateOf(false) }
    var addedHistory by remember(targetGrams) { mutableStateOf(listOf<String>()) }
    var feedbackMessage by remember(targetGrams) { mutableStateOf<String?>(null) }
    var feedbackIsDanger by remember(targetGrams) { mutableStateOf(false) }
    var bowlCompleted by remember(targetGrams) { mutableStateOf(false) }
    var completedCount by rememberSaveable { mutableStateOf(0) }

    val minAcceptable = (targetGrams - 15).coerceAtLeast(25)
    val maxAcceptable = targetGrams + 15
    val isOverfed = currentGrams > maxAcceptable
    val isInRange = currentGrams in minAcceptable..maxAcceptable
    val fillRatio = (currentGrams.toFloat() / targetGrams.coerceAtLeast(1)).coerceIn(0f, 1.25f)

    SectionHeading("Simulador práctico")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("idealBowlSimulatorCard"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.25f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = PetMint, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = QuizCorrect, modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Prepara el plato ideal",
                        style = MaterialTheme.typography.titleMedium,
                        color = PetText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Para $petName · $portionHint",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText
                    )
                }
                Surface(shape = CircleShape, color = PetSky) {
                    Text(
                        "$completedCount listos",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = when {
                    bowlCompleted -> PetMint.copy(alpha = 0.65f)
                    isOverfed || feedbackIsDanger -> PetPeach.copy(alpha = 0.65f)
                    else -> PetSky.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        bowlCompleted -> QuizCorrect.copy(alpha = 0.35f)
                        isOverfed || feedbackIsDanger -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                        else -> PetBlue.copy(alpha = 0.2f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VisualPortionPlate(
                            level = when {
                                currentGrams <= 0 -> 1
                                currentGrams < targetGrams -> 1
                                currentGrams <= maxAcceptable -> 2
                                else -> 3
                            },
                            modifier = Modifier.size(56.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Ración actual",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PetText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "$currentGrams g / $targetGrams g",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isOverfed) MaterialTheme.colorScheme.error else PetBlue,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fillRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = when {
                                    isOverfed -> MaterialTheme.colorScheme.error
                                    isInRange -> QuizCorrect
                                    else -> PetBlue
                                },
                                trackColor = Color.White
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasWater) PetMint else Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.WaterDrop,
                                            contentDescription = null,
                                            tint = if (hasWater) QuizCorrect else PetSecondaryText,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            if (hasWater) "Con agua fresca" else "Falta agua",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasWater) QuizCorrect else PetSecondaryText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(shape = CircleShape, color = Color.White) {
                                    Text(
                                        "Meta: $minAcceptable–$maxAcceptable g",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PetBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    if (addedHistory.isNotEmpty()) {
                        Text(
                            "En el plato: ${addedHistory.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            feedbackMessage?.let { msg ->
                FeedbackText(msg, isError = feedbackIsDanger || isOverfed)
            }

            Text(
                "Toca los alimentos adecuados y evita los dañinos:",
                style = MaterialTheme.typography.labelLarge,
                color = PetText,
                fontWeight = FontWeight.Bold
            )

            ingredients.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isWaterSelected = item.isWater && hasWater
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !bowlCompleted) {
                                    if (item.isToxic) {
                                        feedbackIsDanger = true
                                        feedbackMessage = item.feedback
                                    } else if (item.isWater) {
                                        hasWater = true
                                        feedbackIsDanger = false
                                        feedbackMessage = item.feedback
                                        if (!addedHistory.contains("Agua fresca")) {
                                            addedHistory = addedHistory + "Agua fresca"
                                        }
                                    } else {
                                        val nextGrams = currentGrams + item.grams
                                        currentGrams = nextGrams
                                        addedHistory = addedHistory + item.name
                                        if (nextGrams > maxAcceptable) {
                                            feedbackIsDanger = true
                                            feedbackMessage = "Te pasaste de la porción recomendada ($nextGrams g). Reinicia el plato para medir bien."
                                        } else {
                                            feedbackIsDanger = false
                                            feedbackMessage = item.feedback
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isWaterSelected -> PetMint
                                else -> PetBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isWaterSelected) QuizCorrect.copy(alpha = 0.45f) else PetBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PetText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PetSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        currentGrams = 0
                        hasWater = false
                        addedHistory = emptyList()
                        feedbackMessage = null
                        feedbackIsDanger = false
                        bowlCompleted = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Vaciar plato", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        when {
                            !hasWater -> {
                                feedbackIsDanger = true
                                feedbackMessage = "No olvides agregar agua fresca antes de servir el plato."
                            }
                            currentGrams < minAcceptable -> {
                                feedbackIsDanger = true
                                feedbackMessage = "Aún falta comida ($currentGrams g). Llega al menos a $minAcceptable g."
                            }
                            isOverfed -> {
                                feedbackIsDanger = true
                                feedbackMessage = "Hay demasiada comida ($currentGrams g). Vacía el plato e intenta no pasarte de $maxAcceptable g."
                            }
                            else -> {
                                bowlCompleted = true
                                feedbackIsDanger = false
                                completedCount += 1
                                onSelectSuggestedPortion(suggestedLevel)
                                feedbackMessage = "¡Plato perfecto para $petName ($currentGrams g + agua)! Porción recomendada lista para el dispensador."
                            }
                        }
                    },
                    enabled = !bowlCompleted && (currentGrams > 0 || hasWater),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (bowlCompleted) QuizCorrect else PetBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (bowlCompleted) "¡Plato listo!" else "Servir plato", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CompactFreePortionSelector(
    selectedLevel: Int?,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    val options = remember {
        listOf(
            1 to "Poca",
            2 to "Media",
            3 to "Mucha"
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PetBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Porción del reto libre",
                    style = MaterialTheme.typography.labelLarge,
                    color = PetText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when (selectedLevel) {
                        1 -> "Seleccionada: Poca"
                        2 -> "Seleccionada: Media"
                        3 -> "Seleccionada: Mucha"
                        else -> "Elige al terminar"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PetBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (level, label) ->
                    val isSelected = selectedLevel == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelect(level) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        label = {
                            Text(
                                label,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PetBackground,
                            labelColor = PetText,
                            selectedContainerColor = PetBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

private val QuizBlue = Color(0xFF00658D)
private val QuizCorrect = Color(0xFF176747)

@Composable
private fun QuizCard(color: Color = Color.White, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = color,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
private fun QuizProgressCard(question: Int, total: Int, correct: Boolean?) {
    val progress = question.toFloat() / total
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = PetSky,
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(36.dp)) {
                    PetDog(
                        Modifier.padding(3.dp),
                        when (correct) {
                            true -> DogMood.Happy
                            false -> DogMood.Sad
                            null -> DogMood.Neutral
                        }
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = QuizBlue, modifier = Modifier.size(16.dp))
                        Text("Pregunta $question de $total", style = MaterialTheme.typography.titleSmall, color = PetText, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.CenterStart) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                    color = PetBlue,
                    trackColor = Color.White,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Surface(
                    modifier = Modifier.offset(x = (maxWidth - 20.dp).coerceAtLeast(0.dp) * progress).size(20.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Pets, contentDescription = null, tint = QuizBlue, modifier = Modifier.size(13.dp))
                    }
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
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
private fun AnswerOption(
    letter: String,
    text: String,
    selected: Boolean,
    enabled: Boolean,
    result: Boolean?,
    onClick: () -> Unit
) {
    val optionScale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1f,
        animationSpec = tween(180),
        label = "answerOptionScale"
    )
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .graphicsLayer(scaleX = optionScale, scaleY = optionScale)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(18.dp),
        enabled = enabled,
        border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) accent else PetBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = background,
            contentColor = PetText,
            disabledContainerColor = background,
            disabledContentColor = PetText
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Surface(shape = CircleShape, color = if (selected) accent else PetSky, modifier = Modifier.size(32.dp)) {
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
                Text(if (it) "Correcto" else "Incorrecto", color = accent, style = MaterialTheme.typography.labelMedium)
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
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProfileScreen(
    caregiverName: String,
    onSaveCaregiverName: (String) -> Unit,
    state: PetProfileUiState,
    onNameChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var draftCaregiverName by remember(caregiverName) { mutableStateOf(caregiverName) }
    var caregiverSavedNotice by remember { mutableStateOf<String?>(null) }
    val isProfileComplete = caregiverName.isNotBlank() && state.profile != null

    // 1. Tarjeta resumen de perfil (Cuidador + Mascota)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.25f)),
        colors = CardDefaults.cardColors(containerColor = PetSky),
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
                border = BorderStroke(2.dp, PetBlue.copy(alpha = 0.2f)),
                modifier = Modifier.size(64.dp)
            ) {
                PetDog(Modifier.padding(6.dp), DogMood.Happy)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = Color.White) {
                        Text(
                            if (caregiverName.isNotBlank()) "CUIDADOR: ${caregiverName.uppercase()}" else "PERFIL FAMILIAR",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isProfileComplete) PetMint else PetPeach
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isProfileComplete) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = QuizCorrect, modifier = Modifier.size(11.dp))
                            }
                            Text(
                                if (isProfileComplete) "Completo" else "Pendiente",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isProfileComplete) QuizCorrect else PetBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    state.profile?.name ?: "Tu mascota",
                    style = MaterialTheme.typography.titleLarge,
                    color = PetText,
                    fontWeight = FontWeight.ExtraBold
                )
                if (state.profile != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f)) {
                            Text(
                                state.profile.species,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        state.profile.ageYears?.let { years ->
                            Surface(shape = CircleShape, color = PetMint) {
                                Text(
                                    "$years años",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PetBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Completa tus datos y los de tu mascota abajo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText
                    )
                }
            }
        }
    }

    // 2. Paso 1: Nombre del usuario (cuidador) PRIMERO
    SectionHeading("1. Tus datos")
    ContentCard(containerColor = Color.White) {
        Text(
            "¿Cómo te llamas?",
            style = MaterialTheme.typography.titleSmall,
            color = PetText,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Usaremos tu nombre para saludarte en la pantalla de inicio.",
            style = MaterialTheme.typography.bodySmall,
            color = PetSecondaryText
        )
        OutlinedTextField(
            value = draftCaregiverName,
            onValueChange = {
                draftCaregiverName = it
                caregiverSavedNotice = null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("caregiverNameInput"),
            label = { Text("Tu nombre") },
            placeholder = { Text("Ej. Walter, Sofía…") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
        )
        caregiverSavedNotice?.let { FeedbackText(it) }
        OutlinedButton(
            onClick = {
                onSaveCaregiverName(draftCaregiverName)
                caregiverSavedNotice = if (draftCaregiverName.trim().isNotEmpty()) {
                    "Nombre guardado: ${draftCaregiverName.trim()}"
                } else {
                    "Se restableció el saludo general."
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(50.dp),
            border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = PetSky, contentColor = PetBlue)
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Guardar mi nombre", fontWeight = FontWeight.Bold)
        }
    }

    // 3. Paso 2: Datos de la mascota DESPUÉS
    SectionHeading("2. Datos de tu mascota")
    if (state.isLoading) {
        LoadingStateCard("Cargando los datos de tu mascota…")
    } else if (state.loadErrorMessage != null) {
        ContentCard(containerColor = Color.White) {
            FeedbackText(state.loadErrorMessage, isError = true)
            OutlinedButton(onClick = onRetryLoad, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50.dp)) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reintentar", fontWeight = FontWeight.Bold)
            }
        }
    } else {
        ContentCard(containerColor = Color.White) {
            Text(
                if (state.profile == null) "Registra a tu mascota" else "Información guardada",
                style = MaterialTheme.typography.titleSmall,
                color = PetText,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Pídele ayuda a una persona adulta para guardar o actualizar estos datos.",
                style = MaterialTheme.typography.bodySmall,
                color = PetSecondaryText
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre de la mascota") },
                placeholder = { Text("Ej. Max, Luna…") },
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
                placeholder = { Text("Ej. Perro, gato…") },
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
                    Text("Eliminando perfil…", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
            }
            Button(
                onClick = {
                    if (draftCaregiverName.trim() != caregiverName) {
                        onSaveCaregiverName(draftCaregiverName)
                    }
                    onSave()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = !state.isSaving && !state.isDeleting,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardando…", fontWeight = FontWeight.Bold)
                } else {
                    Text(if (state.profile == null) "Guardar perfil" else "Guardar cambios", fontWeight = FontWeight.Bold)
                }
            }
            if (state.profile != null) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    enabled = !state.isSaving && !state.isDeleting
                ) {
                    Text("Eliminar perfil de mascota", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(PetBlue)
        )
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun WeekdaySelector(selectedDays: Set<Int>, onToggle: (Int) -> Unit) {
    val days = listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        days.forEach { (day, label) ->
            val selected = day in selectedDays
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 46.dp).clickable { onToggle(day) }.semantics {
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
private fun LoadingStateCard(message: String) {
    ContentCard(containerColor = Color.White) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = PetText, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun FeedbackText(message: String, isError: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else Color(0xFFE6F7EF),
        border = BorderStroke(1.dp, if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.25f) else QuizCorrect.copy(alpha = 0.25f))
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isError) Icons.Filled.Info else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else QuizCorrect
            )
            Text(
                message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else PetText,
                fontWeight = FontWeight.Medium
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
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun EmptyStateCard(icon: ImageVector? = null, title: String, description: String, illustration: Int? = null) {
    ContentCard(containerColor = Color.White) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (illustration != null) {
                Image(painterResource(illustration), contentDescription = null, modifier = Modifier.size(width = 76.dp, height = 72.dp), contentScale = ContentScale.Fit)
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = PetCyan, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            }
        }
    }
}
