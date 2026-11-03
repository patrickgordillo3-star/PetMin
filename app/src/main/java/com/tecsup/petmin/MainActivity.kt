package com.tecsup.petmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import android.Manifest
import android.os.Build
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.FeedingMissionRepository
import com.tecsup.petmin.data.DayOfWeekMask
import com.tecsup.petmin.data.FeedingReminderPlanner
import com.tecsup.petmin.data.PlannedFeedingReminder
import com.tecsup.petmin.data.PetMinReminderScheduler
import com.tecsup.petmin.data.ollama.DefaultOllamaChatRepository
import com.tecsup.petmin.data.ollama.OkHttpOllamaChatApi
import com.tecsup.petmin.data.ollama.OllamaConfig
import com.tecsup.petmin.data.PetProfileEntity
import com.tecsup.petmin.data.dispenser.DispenserConfigRepository
import com.tecsup.petmin.data.esp32.Esp32ConnectionRepository
import com.tecsup.petmin.data.esp32.Esp32DeviceCandidate
import com.tecsup.petmin.data.esp32.UnavailableEsp32Transport
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetCard
import com.tecsup.petmin.ui.theme.PetCyan
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetText
import com.tecsup.petmin.ui.theme.PetSky
import com.tecsup.petmin.ui.theme.PetMint
import com.tecsup.petmin.ui.theme.PetPeach
import com.tecsup.petmin.ui.theme.PetLemon
import com.tecsup.petmin.ui.theme.PetLilac
import com.tecsup.petmin.viewmodel.FeedingUiState
import com.tecsup.petmin.viewmodel.FeedingViewModel
import com.tecsup.petmin.viewmodel.DispenserConnectionStatus
import com.tecsup.petmin.viewmodel.DispenserUiState
import com.tecsup.petmin.viewmodel.DispenserViewModel
import com.tecsup.petmin.viewmodel.LearnUiState
import com.tecsup.petmin.viewmodel.LearnViewModel
import com.tecsup.petmin.viewmodel.careQuizQuestions
import com.tecsup.petmin.viewmodel.PetMinViewModelFactory
import com.tecsup.petmin.viewmodel.PetProfileUiState
import com.tecsup.petmin.viewmodel.PetProfileViewModel
import com.tecsup.petmin.ui.components.DogMood
import com.tecsup.petmin.ui.components.PetDog

class MainActivity : ComponentActivity() {
    private val missionLaunch = mutableStateOf<MealMissionLaunch?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        missionLaunch.value = intent.toMealMissionLaunch()
        enableEdgeToEdge()
        setContent { PetMinTheme { PetMinApp(missionLaunch.value) { missionLaunch.value = null } } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        missionLaunch.value = intent.toMealMissionLaunch()
    }
}

private data class MealMissionLaunch(val scheduleId: Long, val scheduledAtEpochMillis: Long, val amountGrams: Int)

private fun android.content.Intent.toMealMissionLaunch(): MealMissionLaunch? {
    if (!hasExtra(PetMinReminderScheduler.EXTRA_MISSION_ID)) return null
    val id = getLongExtra(PetMinReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
    val at = getLongExtra(PetMinReminderScheduler.EXTRA_MISSION_SCHEDULED_AT, -1L)
    val amount = getIntExtra(PetMinReminderScheduler.EXTRA_MISSION_AMOUNT_GRAMS, 0)
    return if (id >= 0 && at >= 0 && amount > 0) MealMissionLaunch(id, at, amount) else null
}

private enum class PetTab(val title: String, val icon: ImageVector) {
    Home("Inicio", Icons.Filled.Home),
    Feeding("Alimentación", Icons.Filled.Restaurant),
    Learn("Aprender", Icons.Filled.School),
    Profile("Perfil", Icons.Filled.Person)
}

@Composable
private fun PetMinApp(missionLaunch: MealMissionLaunch? = null, onMissionConsumed: () -> Unit = {}) {
    var selected by rememberSaveable { mutableStateOf(PetTab.Home) }
    var showDispenserConfig by rememberSaveable { mutableStateOf(false) }
    var isLearningGameOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val repository = remember {
        val database = PetMinDatabase.getInstance(context)
        PetMinRepository(database.petProfileDao(), database.feedingScheduleDao())
    }
    val feedingMissionRepository = remember { FeedingMissionRepository(PetMinDatabase.getInstance(context).feedingOccurrenceDao()) }
    val reminderScheduler = remember { PetMinReminderScheduler(context) }
    val learnRepository = remember {
        DefaultOllamaChatRepository(
            OkHttpOllamaChatApi(baseUrl = OllamaConfig.baseUrl, model = OllamaConfig.model)
        )
    }
    val dispenserConfigRepository = remember { DispenserConfigRepository(PetMinDatabase.getInstance(context).dispenserConfigDao()) }
    val dispenserConnectionRepository = remember { Esp32ConnectionRepository(UnavailableEsp32Transport()) }
    val factory = remember(repository, feedingMissionRepository, reminderScheduler, learnRepository, dispenserConfigRepository, dispenserConnectionRepository) {
        PetMinViewModelFactory(repository, feedingMissionRepository, reminderScheduler, learnRepository, dispenserConfigRepository, dispenserConnectionRepository)
    }
    val profileViewModel: PetProfileViewModel = viewModel(factory = factory)
    val feedingViewModel: FeedingViewModel = viewModel(factory = factory)
    val learnViewModel: LearnViewModel = viewModel(factory = factory)
    val dispenserViewModel: DispenserViewModel = viewModel(factory = factory)
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val feedingState by feedingViewModel.uiState.collectAsStateWithLifecycle()
    val learnState by learnViewModel.uiState.collectAsStateWithLifecycle()
    val dispenserState by dispenserViewModel.uiState.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) feedingViewModel.rescheduleReminders()
        else feedingViewModel.notificationPermissionDenied()
    }
    LaunchedEffect(missionLaunch) {
        missionLaunch?.let {
            selected = PetTab.Learn
            showDispenserConfig = false
            isLearningGameOpen = true
            learnViewModel.startMission(it.scheduleId, it.scheduledAtEpochMillis, it.amountGrams)
            onMissionConsumed()
        }
    }
    Scaffold(
        containerColor = PetBackground,
        topBar = {
            Column {
                PetMinBrand()
                ScreenHeader(selected, showDispenserConfig, isLearningGameOpen)
            }
        },
        floatingActionButton = {
            if (selected == PetTab.Learn && !isLearningGameOpen) {
                ExtendedFloatingActionButton(
                    onClick = { isLearningGameOpen = true },
                    icon = { Icon(Icons.Filled.SportsEsports, contentDescription = null) },
                    text = { Text("Jugar") },
                    containerColor = PetBlue,
                    contentColor = Color.White
                )
            }
        },
        bottomBar = {
            Surface(shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), color = Color.White, shadowElevation = 8.dp) {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                PetTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = {
                            selected = tab
                            showDispenserConfig = false
                            isLearningGameOpen = false
                        },
                        icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                        label = { Text(tab.title, style = MaterialTheme.typography.labelMedium) },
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
        ScreenContent(
            tab = selected,
            modifier = Modifier.fillMaxSize().padding(padding),
            onNavigate = { selected = it; showDispenserConfig = false },
            showDispenserConfig = showDispenserConfig,
            onOpenDispenserConfig = { showDispenserConfig = true },
            onCloseDispenserConfig = { showDispenserConfig = false },
            profileState = profileState,
            feedingState = feedingState,
            profileViewModel = profileViewModel,
            feedingViewModel = feedingViewModel,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else feedingViewModel.rescheduleReminders()
            },
            learnState = learnState,
            learnViewModel = learnViewModel,
            isLearningGameOpen = isLearningGameOpen,
            onCloseLearningGame = { isLearningGameOpen = false },
            dispenserState = dispenserState,
            dispenserViewModel = dispenserViewModel
        )
    }
}

@Composable
private fun PetMinBrand() {
    Column(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(top = 4.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Pets, contentDescription = null, tint = Color(0xFFFFB900), modifier = Modifier.size(31.dp))
            Text("Pet", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
            Text("Min", style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.ExtraBold)
        }
        Box(Modifier.padding(top = 1.dp).size(width = 74.dp, height = 4.dp).background(Color(0xFFFFC62E), RoundedCornerShape(50)))
    }
}

@Composable
private fun ScreenHeader(
    tab: PetTab,
    showDispenserConfig: Boolean = false,
    isLearningGameOpen: Boolean = false
) {
    val (title, subtitle) = if (tab == PetTab.Learn && isLearningGameOpen) {
        "Juego educativo" to "Aprendamos a cuidar a nuestras mascotas"
    } else {
        when (tab) {
            PetTab.Home -> "Hola, familia" to "Cuidar y aprender empieza en casa"
            PetTab.Feeding -> if (showDispenserConfig) {
                "Configurar dispensador" to "Mi dispensador · preparación Wi-Fi local"
            } else {
                "Alimentación" to "Rutinas y actividad del dispensador"
            }
            PetTab.Learn -> "Aprende a cuidar" to "Ideas para el bienestar de tu mascota"
            PetTab.Profile -> "Tu mascota" to "Información y aprendizaje familiar"
        }
    }

    Surface(color = PetBackground) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
            shape = RoundedCornerShape(24.dp),
            color = when (tab) {
                PetTab.Home -> PetSky
                PetTab.Feeding -> PetMint
                PetTab.Learn -> PetLilac
                PetTab.Profile -> PetPeach
            }
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PetDog(
                    Modifier.size(width = 48.dp, height = 60.dp),
                    if (tab == PetTab.Learn) DogMood.Happy else DogMood.Neutral
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = tint),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 172.dp)) {
            Image(painterResource(R.drawable.pet_garden_strip), null, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(66.dp), contentScale = ContentScale.FillBounds)
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                    Text(description, style = MaterialTheme.typography.bodyLarge, color = PetText)
                }
                PetDog(Modifier.size(width = 106.dp, height = 112.dp), mood)
            }
        }
    }
}

@Composable
private fun ScreenContent(
    tab: PetTab,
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
    isLearningGameOpen: Boolean,
    onCloseLearningGame: () -> Unit,
    dispenserState: DispenserUiState,
    dispenserViewModel: DispenserViewModel
) {
    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = if (tab == PetTab.Learn && !isLearningGameOpen) 88.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        when (tab) {
            PetTab.Home -> HomeScreen(onNavigate, feedingState)
            PetTab.Feeding -> if (showDispenserConfig) {
                DispenserConfigurationScreen(
                    state = dispenserState,
                    onNameChange = dispenserViewModel::updateDeviceName,
                    onHostChange = dispenserViewModel::updateHostAddress,
                    onSave = dispenserViewModel::saveConfiguration,
                    onSearch = dispenserViewModel::searchDevices,
                    onSelectCandidate = dispenserViewModel::selectCandidate,
                    onConnect = dispenserViewModel::connect,
                    onCheck = dispenserViewModel::checkConnection,
                    onUnlink = dispenserViewModel::unlink,
                    onBack = onCloseDispenserConfig
                )
            } else FeedingScreen(
                state = feedingState,
                dispenserState = dispenserState,
                onOpenDispenserConfig = onOpenDispenserConfig,
                onNameChange = feedingViewModel::updateName,
                onTimeChange = feedingViewModel::updateTime,
                onAmountChange = feedingViewModel::updateAmount,
                onWeekdayToggle = feedingViewModel::toggleWeekday,
                onSave = feedingViewModel::saveSchedule,
                onEdit = feedingViewModel::beginEditing,
                onDelete = feedingViewModel::deleteSchedule,
                onActiveChange = feedingViewModel::setScheduleActive,
                onRequestNotifications = onRequestNotifications,
                onCancel = feedingViewModel::cancelEditing
            )
            PetTab.Learn -> if (isLearningGameOpen) {
                LearningGameScreen(
                    state = learnState,
                    onBack = onCloseLearningGame,
                    onQuizSelect = learnViewModel::selectQuizAnswer,
                    onQuizSubmit = learnViewModel::submitQuizAnswer,
                    onQuizRetry = learnViewModel::retryQuizAnswer,
                    onQuizNext = learnViewModel::nextQuizQuestion,
                    onQuizRestart = learnViewModel::restartQuiz,
                    onQuizRetrySave = learnViewModel::retryMissionSave
                )
            } else LearnScreen(
                state = learnState,
                onQuestionChange = learnViewModel::updateQuestion,
                onSendQuestion = learnViewModel::sendQuestion,
                onRetry = learnViewModel::retryLastQuestion
            )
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
private fun HomeScreen(onNavigate: (PetTab) -> Unit, feedingState: FeedingUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = PetSky),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 210.dp)) {
            Image(
                painter = painterResource(R.drawable.pet_garden_strip),
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(105.dp),
                contentScale = ContentScale.FillBounds
            )
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("¡Hola, cuidador!", style = MaterialTheme.typography.headlineSmall, color = PetText, fontWeight = FontWeight.ExtraBold)
                    Text("Aprendamos juntos a cuidar y darle la mejor vida a tu mascota.", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Button(
                        onClick = { onNavigate(PetTab.Learn) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PetBlue, contentColor = Color.White)
                    ) {
                        Text("Ver preguntas y misiones", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.size(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            PetDog(Modifier.size(width = 92.dp, height = 118.dp), DogMood.Happy)
            }
        }
    }

    val now = System.currentTimeMillis()
    val nextMeal = feedingState.schedules.filter { it.isActive }.mapNotNull { schedule ->
        runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull()
    }.minByOrNull { it.second.scheduledAtEpochMillis }
    ContentCard(containerColor = PetMint) {
        Text("Próxima comida", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
        if (nextMeal == null) {
            Text("Todavía no hay una rutina activa.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
        } else {
            val (schedule, occurrence) = nextMeal
            Text(schedule.name, style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.ExtraBold)
            Text(
                "${java.text.SimpleDateFormat("EEEE d 'de' MMMM · HH:mm", java.util.Locale.forLanguageTag("es-PE")).format(java.util.Date(occurrence.scheduledAtEpochMillis))} · ${schedule.amountGrams} g",
                style = MaterialTheme.typography.bodyLarge,
                color = PetText
            )
            Text("Misión educativa opcional. La familia puede alimentar a su mascota sin completarla.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
        }
    }

    SectionHeading("Un hogar lleno de cuidados")
    ContentCard(containerColor = PetLemon) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.pet_feeder), contentDescription = "Ilustración de un dispensador para mascotas", modifier = Modifier.size(112.dp), contentScale = ContentScale.Fit)
            Box(Modifier.width(2.dp).height(92.dp).background(Color(0xFFFFD778), RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("El dispensador", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text("La conexión aún no está disponible. Los horarios quedan en el dispositivo y no activan el equipo.", style = MaterialTheme.typography.bodyMedium, color = PetText)
            }
        }
    }

    SectionHeading("¿Qué hacemos hoy?")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickLinkCard(
            modifier = Modifier.weight(1f),
            title = "Ir a alimentación",
            illustration = R.drawable.pet_food_bowl,
            color = PetMint,
            onClick = { onNavigate(PetTab.Feeding) }
        )
        QuickLinkCard(
            modifier = Modifier.weight(1f),
            title = "Ver perfil de mascota",
            illustration = R.drawable.pet_clipboard,
            color = PetLilac,
            onClick = { onNavigate(PetTab.Profile) }
        )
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
        border = BorderStroke(2.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(painterResource(illustration), contentDescription = null, modifier = Modifier.size(width = 80.dp, height = 68.dp), contentScale = ContentScale.Fit)
            Text(title, style = MaterialTheme.typography.bodyLarge, color = PetText, fontWeight = FontWeight.Bold)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir $title", tint = PetBlue, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun FeedingScreen(
    state: FeedingUiState,
    dispenserState: DispenserUiState,
    onOpenDispenserConfig: () -> Unit,
    onNameChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onWeekdayToggle: (Int) -> Unit,
    onSave: () -> Unit,
    onEdit: (FeedingScheduleEntity) -> Unit,
    onDelete: (FeedingScheduleEntity) -> Unit,
    onActiveChange: (FeedingScheduleEntity, Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onCancel: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<FeedingScheduleEntity?>(null) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(state.noticeMessage, state.editingId) {
        if (state.editingId == null && state.noticeMessage?.startsWith("Rutina guardada") == true) showForm = false
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = PetMint),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 188.dp)) {
            Image(painterResource(R.drawable.pet_garden_strip), null, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(82.dp), contentScale = ContentScale.FillBounds)
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Rutinas con cariño", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.ExtraBold)
                    Text("Organiza las comidas de tu mascota. Un adulto puede alimentarla aunque no completes la misión; esta rutina solo recuerda.", style = MaterialTheme.typography.bodyMedium, color = PetText)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = PetSecondaryText, modifier = Modifier.size(16.dp))
                        Text(dispenserState.status.label, style = MaterialTheme.typography.labelMedium, color = PetSecondaryText)
                    }
                }
                PetDog(Modifier.size(width = 94.dp, height = 112.dp), DogMood.Neutral)
            }
        }
    }

    ContentCard(containerColor = PetSky) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painterResource(R.drawable.pet_feeder),
                contentDescription = "Ilustración del dispensador",
                modifier = Modifier.size(width = 74.dp, height = 72.dp),
                contentScale = ContentScale.Fit
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Mi dispensador", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(
                    if (dispenserState.config == null) "Configura los datos locales del dispositivo." else "${dispenserState.config.deviceName} · ${dispenserState.status.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            }
        }
        OutlinedButton(onClick = onOpenDispenserConfig, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Configurar dispensador")
        }
    }

    SectionHeading("Rutinas de alimentación")
    val now = System.currentTimeMillis()
    val nextMeal = state.schedules.filter { it.isActive }.mapNotNull { schedule ->
        runCatching { schedule to FeedingReminderPlanner.next(schedule, now) }.getOrNull()
    }.minByOrNull { it.second.scheduledAtEpochMillis }
    if (nextMeal != null) {
        val (nextSchedule, nextOccurrence) = nextMeal
        ContentCard(containerColor = PetSky) {
            Text("Próxima comida · ${nextSchedule.name}", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Text("${java.text.SimpleDateFormat("EEE d MMM · HH:mm", java.util.Locale.forLanguageTag("es-PE")).format(java.util.Date(nextOccurrence.scheduledAtEpochMillis))} · ${nextSchedule.amountGrams} g", style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.ExtraBold)
            Text("Aviso educativo ${nextSchedule.notificationLeadMinutes} minutos antes. La hora del aviso puede variar por Android y sus permisos.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
        }
    } else {
        EmptyStateCard(icon = Icons.Filled.AccessTime, title = "Sin comidas activas", description = "Agrega una rutina para organizar la próxima comida.")
    }
    OutlinedButton(onClick = onRequestNotifications, modifier = Modifier.fillMaxWidth()) { Text("Activar avisos educativos") }
    if (state.isLoading) {
        CircularProgressIndicator(color = PetBlue)
    } else if (state.schedules.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Filled.AccessTime,
            title = "No hay horarios configurados",
            description = "Agrega un horario para guardarlo localmente. No activará el dispensador.",
            illustration = R.drawable.pet_food_bowl
        )
    } else {
        state.schedules.sortedBy { it.timeMinutes }.forEach { schedule ->
            FeedingScheduleCard(
                schedule = schedule,
                onEdit = { onEdit(schedule); showForm = true },
                onDelete = { pendingDelete = schedule },
                onActiveChange = { enabled -> onActiveChange(schedule, enabled) }
            )
        }
    }

    Button(
        onClick = { onCancel(); showForm = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = RoundedCornerShape(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
    ) {
        Text("Agregar comida", fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Filled.AccessTime, contentDescription = null)
    }
    if (showForm) ContentCard(containerColor = PetLemon) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("RUTINA RECURRENTE", style = MaterialTheme.typography.labelMedium, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text(if (state.editingId == null) "Nueva comida" else "Editar comida", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
                }
                Image(painterResource(R.drawable.pet_feeder), contentDescription = null, modifier = Modifier.size(76.dp), contentScale = ContentScale.Fit)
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
            Text("Hora de la comida", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = {
                    val parts = state.time.split(":")
                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
                    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    android.app.TimePickerDialog(context, { _, selectedHour, selectedMinute ->
                        onTimeChange("%02d:%02d".format(selectedHour, selectedMinute))
                    }, hour, minute, true).show()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text(if (state.time.isBlank()) "Seleccionar hora (24 h)" else state.time) }
            Text("Se repite", style = MaterialTheme.typography.labelLarge, color = PetText, fontWeight = FontWeight.SemiBold)
            WeekdaySelector(state.selectedWeekdays, onWeekdayToggle)
            OutlinedTextField(
                value = state.amountGrams,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cantidad de alimento (gramos)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            state.errorMessage?.let { FeedbackText(it, isError = true) }
            state.noticeMessage?.let { FeedbackText(it) }
            Text("Aviso educativo: 30 minutos antes de la comida.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            Text("La rutina no acciona el dispensador. La misión es opcional y no reemplaza la alimentación de tu mascota.", style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) {
                Text(if (state.editingId == null) "Guardar comida" else "Guardar cambios")
            }
            if (state.editingId != null) {
                OutlinedButton(onClick = { onCancel(); showForm = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Cancelar edición")
                }
            }
            if (state.editingId == null) {
                TextButton(onClick = { onCancel(); showForm = false }, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }

    SectionHeading("Historial de alimentación")
    EmptyStateCard(
        title = "Aún no hay registros",
        description = "No hay entregas físicas confirmadas. El historial de alimentación solo se actualizará con una respuesta válida del ESP32.",
        illustration = R.drawable.pet_clipboard
    )
    if (state.missionHistory.isNotEmpty()) {
        SectionHeading("Progreso de misiones")
        state.missionHistory.forEach { mission ->
            val date = java.text.SimpleDateFormat("dd/MM · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(mission.scheduledAtEpochMillis))
            ContentCard(containerColor = if (mission.missionStatus == "COMPLETED") PetMint else PetSky) {
                Text("Comida del $date", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(
                    if (mission.missionStatus == "COMPLETED") "Misión completada · ${mission.pointsAwarded} puntos educativos"
                    else "Misión en progreso · ${mission.correctAnswers} de ${mission.questionCount} respuestas correctas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            }
        }
    }

    Text(
        "Guardar un horario aquí no dispensa alimento. Consulta con un veterinario para definir una porción adecuada para tu mascota.",
        modifier = Modifier.padding(horizontal = 2.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = PetSecondaryText
    )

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
private fun DispenserConfigurationScreen(
    state: DispenserUiState,
    onNameChange: (String) -> Unit,
    onHostChange: (String) -> Unit,
    onSave: () -> Unit,
    onSearch: () -> Unit,
    onSelectCandidate: (Esp32DeviceCandidate) -> Unit,
    onConnect: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onUnlink: () -> Unit,
    onBack: () -> Unit
) {
    var authorizeAdult by remember { mutableStateOf(false) }
    var confirmUnlink by remember { mutableStateOf(false) }

    MascotHeroCard(
        title = "Mi dispensador",
        description = "Prepara una conexión local segura con el ESP32.",
        tint = PetMint,
        mood = DogMood.Neutral
    )

    val statusColor = when (state.status) {
        DispenserConnectionStatus.CONNECTED -> Color(0xFF268454)
        DispenserConnectionStatus.ERROR -> MaterialTheme.colorScheme.error
        DispenserConnectionStatus.SEARCHING, DispenserConnectionStatus.CONNECTING -> PetBlue
        DispenserConnectionStatus.NOT_CONFIGURED, DispenserConnectionStatus.DISCONNECTED -> PetSecondaryText
    }
    ContentCard(containerColor = when (state.status) {
        DispenserConnectionStatus.CONNECTED -> PetMint
        DispenserConnectionStatus.ERROR -> Color(0xFFFFECE8)
        DispenserConnectionStatus.SEARCHING, DispenserConnectionStatus.CONNECTING -> PetSky
        DispenserConnectionStatus.NOT_CONFIGURED, DispenserConnectionStatus.DISCONNECTED -> PetLemon
    }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.pet_feeder), contentDescription = null, modifier = Modifier.size(76.dp), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Estado del dispositivo", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(state.status.label, style = MaterialTheme.typography.titleLarge, color = statusColor, fontWeight = FontWeight.Bold)
            }
        }
        if (state.isBusy || state.status == DispenserConnectionStatus.SEARCHING || state.status == DispenserConnectionStatus.CONNECTING) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp), color = PetBlue)
        }
        state.errorMessage?.let { FeedbackText(it, isError = true) }
        state.noticeMessage?.let { FeedbackText(it) }
    }

    ContentCard(containerColor = PetSky) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Configuración local", style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
            Text("Solo se guardan el nombre y la dirección local. No introduzcas ni guardes contraseñas Wi-Fi aquí.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            OutlinedTextField(
                value = state.deviceName,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre del dispositivo") },
                singleLine = true,
                enabled = !state.isBusy && state.status != DispenserConnectionStatus.CONNECTED,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            OutlinedTextField(
                value = state.hostAddress,
                onValueChange = onHostChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Dirección local") },
                placeholder = { Text("IP o nombre local asignado al ESP32") },
                supportingText = { Text("Sin protocolo, ruta ni contraseña") },
                singleLine = true,
                enabled = !state.isBusy && state.status != DispenserConnectionStatus.CONNECTED,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                enabled = !state.isBusy && state.status != DispenserConnectionStatus.CONNECTED,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) { Text("Guardar configuración local") }
        }
    }

    if (state.candidates.isNotEmpty()) {
        SectionHeading("Dispositivos encontrados")
        state.candidates.forEach { candidate ->
            ContentCard(containerColor = PetMint) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(candidate.deviceName, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    Text(candidate.hostAddress, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    OutlinedButton(onClick = { onSelectCandidate(candidate) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Usar estos datos")
                    }
                }
            }
        }
    }

    SectionHeading("Conexión")
    ContentCard(containerColor = PetLemon) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onSearch, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Buscar dispositivos")
            }
            Button(
                onClick = { authorizeAdult = true },
                enabled = !state.isBusy && state.config != null && state.status != DispenserConnectionStatus.CONNECTED,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) { Text("Conectar (requiere autorización adulta)") }
            OutlinedButton(onClick = onCheck, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Comprobar conexión")
            }
            TextButton(
                onClick = { confirmUnlink = true },
                enabled = !state.isBusy && state.config != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Desvincular configuración local") }
        }
    }

    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Preparación, sin conexión física", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
            Text(
                "El firmware y el protocolo del ESP32 no están definidos; esta versión no busca ni conecta hardware, no controla motores y no dispensa alimento. La simulación de respuestas se usa solo en pruebas automatizadas.",
                style = MaterialTheme.typography.bodyMedium,
                color = PetSecondaryText
            )
        }
    }

    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Volver a Alimentación")
    }

    if (state.isLoading) {
        CircularProgressIndicator(color = PetBlue)
    }

    if (authorizeAdult) {
        AlertDialog(
            onDismissRequest = { authorizeAdult = false },
            title = { Text("Autorización del adulto") },
            text = { Text("La vinculación requiere que una persona adulta responsable la autorice. No se activará ningún mecanismo de dispensación.") },
            confirmButton = {
                TextButton(onClick = {
                    authorizeAdult = false
                    onConnect(true)
                }) { Text("Autorizar y continuar") }
            },
            dismissButton = { TextButton(onClick = { authorizeAdult = false }) { Text("Cancelar") } }
        )
    }

    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            title = { Text("Desvincular dispositivo") },
            text = { Text("Se borrará el nombre y la dirección local guardados en PetMin. No se enviará un comando de reinicio al ESP32.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnlink = false
                    onUnlink()
                }) { Text("Desvincular") }
            },
            dismissButton = { TextButton(onClick = { confirmUnlink = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun LearnScreen(
    state: LearnUiState,
    onQuestionChange: (String) -> Unit,
    onSendQuestion: () -> Unit,
    onRetry: () -> Unit
) {
    SectionHeading("Pregunta a PetMin")
    ContentCard(containerColor = PetSky) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.pet_speech_bubbles), contentDescription = "Ilustración de conversación educativa", modifier = Modifier.size(width = 84.dp, height = 76.dp), contentScale = ContentScale.Fit)
                Box(Modifier.width(2.dp).height(58.dp).background(PetBlue.copy(alpha = .25f), RoundedCornerShape(50)))
                Text("Resuelve tus dudas sobre el cuidado de perros y gatos reales.", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = PetText)
            }
            if (state.messages.isEmpty()) {
                Text(
                    "Aún no hay una conversación. Escribe una pregunta para empezar.",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            }
            state.messages.forEach { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (message.role == "user") Color(0xFFEAF5FC) else Color(0xFFF4FAFD)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (message.role == "user") "Tú" else "PetMin",
                            style = MaterialTheme.typography.labelLarge,
                            color = PetBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(message.content, style = MaterialTheme.typography.bodyLarge, color = PetText)
                    }
                }
            }
            if (state.isResponding) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PetBlue, strokeWidth = 2.dp)
                    Text("PetMin está preparando una respuesta...", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
            }
            state.errorMessage?.let { error ->
                Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    enabled = !state.isResponding
                ) { Text("Reintentar") }
            }
            OutlinedTextField(
                value = state.question,
                onValueChange = onQuestionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Tu pregunta") },
                placeholder = { Text("Por ejemplo: ¿por qué necesita agua limpia?") },
                enabled = !state.isResponding,
                minLines = 2,
                maxLines = 4
            )
            Button(
                onClick = onSendQuestion,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = !state.isResponding && state.question.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) { Text("Enviar pregunta", style = MaterialTheme.typography.labelLarge) }
        }
    }


}

@Composable
private fun LearningGameScreen(
    state: LearnUiState,
    onBack: () -> Unit,
    onQuizSelect: (Int) -> Unit,
    onQuizSubmit: () -> Unit,
    onQuizRetry: () -> Unit,
    onQuizNext: () -> Unit,
    onQuizRestart: () -> Unit,
    onQuizRetrySave: () -> Unit
) {
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(50)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("Volver al chat")
    }
    MascotHeroCard("Reto de cuidado responsable", "Responde las preguntas y aprende junto a tu familia.", PetLilac)
    SectionHeading("Reto de cuidado responsable")
    val quizPassed = state.quizQuestionIndex == careQuizQuestions.lastIndex && state.quizAnswered && state.quizCorrect == true
    val quizFinished = quizPassed && (state.mission == null || state.mission.missionStatus == "COMPLETED")
    val quizQuestion = careQuizQuestions[state.quizQuestionIndex]
    ContentCard(containerColor = PetLemon) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(50), color = when (state.quizCorrect) {
                    true -> Color(0xFFDDF4E6)
                    false -> Color(0xFFFFE4E1)
                    null -> Color.White
                }, modifier = Modifier.size(78.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        PetDog(Modifier.size(70.dp), when (state.quizCorrect) { true -> DogMood.Happy; false -> DogMood.Sad; null -> DogMood.Neutral })
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Perrito guía", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                    Text(when (state.quizCorrect) { true -> "¡Muy bien! ¡Respuesta correcta!"; false -> "No te preocupes, aprendemos juntos."; null -> "¡Vamos a aprender juntos!" }, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
            }
            if (quizFinished) {
                Text(
                    if (state.mission != null) "¡Misión completada! Ganaste 10 puntos educativos. Esta recompensa no autoriza ni inicia una entrega." else "¡Terminaste el reto! Lograste ${state.quizScore} de ${careQuizQuestions.size} respuestas correctas.",
                    style = MaterialTheme.typography.titleLarge,
                    color = PetText,
                    fontWeight = FontWeight.Bold
                )
                state.missionSaveError?.let { FeedbackText(it, isError = true) }
                Button(onClick = onQuizRestart, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50)) { Text("Volver a jugar") }
            } else if (quizPassed) {
                if (state.missionSaveError != null) {
                    FeedbackText(state.missionSaveError, isError = true)
                    OutlinedButton(onClick = onQuizRetrySave, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50)) { Text("Reintentar guardar la misión") }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = PetBlue, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("Guardando el resultado de la misión…", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                    }
                }
            } else {
                state.mission?.let { mission ->
                    Text("Misión de la comida · ${java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(mission.scheduledAtEpochMillis))}", style = MaterialTheme.typography.labelLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text("Progreso familiar: ${state.completedMissions} misiones · ${state.totalPoints} puntos", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
                }
                state.missionSaveError?.let { FeedbackText(it, isError = true) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pregunta ${state.quizQuestionIndex + 1} de ${careQuizQuestions.size}", style = MaterialTheme.typography.labelLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                    Text("· ${quizQuestion.topic}", style = MaterialTheme.typography.labelLarge, color = PetText)
                }
                LinearProgressIndicator(
                    progress = { (state.quizQuestionIndex + 1).toFloat() / careQuizQuestions.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = PetBlue,
                    trackColor = Color.White,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Text(quizQuestion.prompt, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
                quizQuestion.options.forEachIndexed { index, option ->
                    AnswerOption("${('A' + index)}. $option", state.quizSelectedAnswer == index, enabled = !state.quizAnswered) { onQuizSelect(index) }
                }
                when {
                    !state.quizAnswered -> Button(onClick = onQuizSubmit, enabled = state.quizSelectedAnswer != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(50)) { Text("Comprobar respuesta") }
                    state.quizCorrect == false -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFFFE6E2)) {
                            Text("${quizQuestion.explanation} ¡Inténtalo de nuevo!", Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = PetText)
                        }
                        OutlinedButton(onClick = onQuizRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50)) { Text("Intentar de nuevo") }
                    }
                    state.quizCorrect == true -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFDDF4E6)) {
                            Text(quizQuestion.explanation, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = PetText)
                        }
                        if (state.quizQuestionIndex < careQuizQuestions.lastIndex) {
                            Button(onClick = onQuizNext, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(50)) { Text("Siguiente pregunta") }
                        }
                    }
                }
            }
        }
    }

    SectionHeading("Misiones para hacer juntos")
    MissionCard("Comprueba el agua", "Revisa el recipiente de tu mascota y cambia el agua si hace falta.", R.drawable.pet_water_bowl, PetSky)
    MissionCard("Un momento de juego", "Dedica un rato a jugar con tu mascota de una forma segura para ella.", R.drawable.pet_dog_happy, PetMint)
    MissionCard("Un espacio limpio", "Con ayuda de un adulto, revisa que su lugar de descanso esté limpio y cómodo.", R.drawable.pet_clipboard, PetLilac)
    Text(
        "Estas actividades son para cuidar a una mascota real. El cuestionario es educativo y no controla el dispensador.",
        modifier = Modifier.padding(horizontal = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        color = PetSecondaryText
    )
}

@Composable
private fun AnswerOption(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        enabled = enabled,
        border = BorderStroke(1.dp, if (selected) PetBlue else PetBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) Color(0xFFDCEFFC) else PetCard,
            contentColor = PetText
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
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
                description = "Ingresa sus datos para guardarlos en este dispositivo.",
                illustration = R.drawable.pet_clipboard
            )
        } else {
            ContentCard(containerColor = Color(0xFFEAF5FC)) {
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
                label = { Text("Edad en años (opcional)") },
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
                Text("Retos y avances educativos", style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text("${learnState.completedMissions} misiones completadas · ${learnState.totalPoints} puntos educativos", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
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
    Text(title, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
}

@Composable
private fun FeedingScheduleCard(
    schedule: FeedingScheduleEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActiveChange: (Boolean) -> Unit
) {
    ContentCard(containerColor = PetMint) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.pet_food_bowl), contentDescription = null, modifier = Modifier.size(width = 72.dp, height = 66.dp), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(schedule.name, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(formatTime(schedule.timeMinutes), style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.Bold)
                Text("${schedule.amountGrams} g de alimento", style = MaterialTheme.typography.bodyLarge, color = PetText)
                Text(formatWeekdays(schedule.daysOfWeekMask), style = MaterialTheme.typography.bodySmall, color = PetSecondaryText)
                Text("Aviso ${schedule.notificationLeadMinutes} min antes", style = MaterialTheme.typography.labelSmall, color = PetSecondaryText)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (schedule.isActive) "Rutina activa" else "Rutina pausada", style = MaterialTheme.typography.labelLarge, color = PetSecondaryText)
                Switch(checked = schedule.isActive, onCheckedChange = onActiveChange)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Editar") }
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Eliminar") }
            }
        }
    }
}

@Composable
private fun WeekdaySelector(selectedDays: Set<Int>, onToggle: (Int) -> Unit) {
    val days = listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        days.forEach { (day, label) ->
            val selected = day in selectedDays
            Surface(
                modifier = Modifier.weight(1f).height(42.dp).clickable { onToggle(day) },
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
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else PetSecondaryText
    )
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
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, Color.White),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) { content() }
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

@Composable
private fun MissionCard(title: String, description: String, illustration: Int, tint: Color) {
    ContentCard(containerColor = tint) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(illustration), contentDescription = null, modifier = Modifier.size(width = 88.dp, height = 82.dp), contentScale = ContentScale.Fit)
            Box(Modifier.width(2.dp).height(64.dp).background(Color.White.copy(alpha = .9f), RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PetText, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = PetText)
            }
        }
    }
}
