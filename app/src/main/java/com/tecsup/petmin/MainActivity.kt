package com.tecsup.petmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.PetMinRepository
import com.tecsup.petmin.data.ollama.DefaultOllamaChatRepository
import com.tecsup.petmin.data.ollama.OkHttpOllamaChatApi
import com.tecsup.petmin.data.ollama.OllamaConfig
import com.tecsup.petmin.data.PetProfileEntity
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetCard
import com.tecsup.petmin.ui.theme.PetCyan
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetText
import com.tecsup.petmin.viewmodel.FeedingUiState
import com.tecsup.petmin.viewmodel.FeedingViewModel
import com.tecsup.petmin.viewmodel.LearnUiState
import com.tecsup.petmin.viewmodel.LearnViewModel
import com.tecsup.petmin.viewmodel.PetMinViewModelFactory
import com.tecsup.petmin.viewmodel.PetProfileUiState
import com.tecsup.petmin.viewmodel.PetProfileViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PetMinTheme { PetMinApp() } }
    }
}

private enum class PetTab(val title: String, val icon: ImageVector) {
    Home("Inicio", Icons.Filled.Home),
    Feeding("Alimentación", Icons.Filled.Restaurant),
    Learn("Aprender", Icons.Filled.School),
    Profile("Perfil", Icons.Filled.Person)
}

@Composable
private fun PetMinApp() {
    var selected by rememberSaveable { mutableStateOf(PetTab.Home) }
    val context = LocalContext.current.applicationContext
    val repository = remember {
        val database = PetMinDatabase.getInstance(context)
        PetMinRepository(database.petProfileDao(), database.feedingScheduleDao())
    }
    val learnRepository = remember {
        DefaultOllamaChatRepository(
            OkHttpOllamaChatApi(baseUrl = OllamaConfig.baseUrl, model = OllamaConfig.model)
        )
    }
    val factory = remember(repository, learnRepository) { PetMinViewModelFactory(repository, learnRepository) }
    val profileViewModel: PetProfileViewModel = viewModel(factory = factory)
    val feedingViewModel: FeedingViewModel = viewModel(factory = factory)
    val learnViewModel: LearnViewModel = viewModel(factory = factory)
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val feedingState by feedingViewModel.uiState.collectAsStateWithLifecycle()
    val learnState by learnViewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = PetBackground,
        topBar = { ScreenHeader(selected) },
        bottomBar = {
            NavigationBar(containerColor = PetCard, tonalElevation = 0.dp) {
                PetTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = { selected = tab },
                        icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                        label = { Text(tab.title, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PetBlue,
                            selectedTextColor = PetBlue,
                            indicatorColor = Color(0xFFE5F2FC),
                            unselectedIconColor = PetSecondaryText,
                            unselectedTextColor = PetSecondaryText
                        )
                    )
                }
            }
        }
    ) { padding ->
        ScreenContent(
            tab = selected,
            modifier = Modifier.fillMaxSize().padding(padding),
            onNavigate = { selected = it },
            profileState = profileState,
            feedingState = feedingState,
            profileViewModel = profileViewModel,
            feedingViewModel = feedingViewModel,
            learnState = learnState,
            learnViewModel = learnViewModel
        )
    }
}

@Composable
private fun ScreenHeader(tab: PetTab) {
    val (title, subtitle) = when (tab) {
        PetTab.Home -> "Hola, familia" to "Cuidar y aprender empieza en casa"
        PetTab.Feeding -> "Alimentación" to "Rutinas y actividad del dispensador"
        PetTab.Learn -> "Aprende a cuidar" to "Ideas para el bienestar de tu mascota"
        PetTab.Profile -> "Tu mascota" to "Información y aprendizaje familiar"
    }
    Surface(color = PetCard) {
        Column(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = PetText, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
        }
    }
}

@Composable
private fun ScreenContent(
    tab: PetTab,
    modifier: Modifier = Modifier,
    onNavigate: (PetTab) -> Unit,
    profileState: PetProfileUiState,
    feedingState: FeedingUiState,
    profileViewModel: PetProfileViewModel,
    feedingViewModel: FeedingViewModel,
    learnState: LearnUiState,
    learnViewModel: LearnViewModel
) {
    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        when (tab) {
            PetTab.Home -> HomeScreen(onNavigate)
            PetTab.Feeding -> FeedingScreen(
                state = feedingState,
                onTimeChange = feedingViewModel::updateTime,
                onAmountChange = feedingViewModel::updateAmount,
                onSave = feedingViewModel::saveSchedule,
                onEdit = feedingViewModel::beginEditing,
                onDelete = feedingViewModel::deleteSchedule,
                onCancel = feedingViewModel::cancelEditing
            )
            PetTab.Learn -> LearnScreen(
                state = learnState,
                onQuestionChange = learnViewModel::updateQuestion,
                onSendQuestion = learnViewModel::sendQuestion,
                onRetry = learnViewModel::retryLastQuestion
            )
            PetTab.Profile -> ProfileScreen(
                state = profileState,
                onNameChange = profileViewModel::updateName,
                onSpeciesChange = profileViewModel::updateSpecies,
                onAgeChange = profileViewModel::updateAge,
                onSave = profileViewModel::saveProfile,
                onDelete = profileViewModel::deleteProfile
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HomeScreen(onNavigate: (PetTab) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = PetBlue
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Cuidado que se aprende", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                "Pequeñas acciones ayudan a que tu mascota real esté sana y segura.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Button(
                onClick = { onNavigate(PetTab.Learn) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PetBlue)
            ) {
                Text("Ver preguntas y misiones", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    SectionHeading("Dispensador")
    ContentCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.WifiOff, contentDescription = null, tint = PetSecondaryText, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Conexión aún no disponible", style = MaterialTheme.typography.titleMedium, color = PetText)
                Text(
                    "La integración con el dispensador todavía no está implementada. No hay lecturas disponibles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetSecondaryText
                )
            }
        }
    }

    SectionHeading("Accesos rápidos")
    OutlinedButton(
        onClick = { onNavigate(PetTab.Feeding) },
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PetBorder),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text("Ir a alimentación", style = MaterialTheme.typography.labelLarge)
    }
    OutlinedButton(
        onClick = { onNavigate(PetTab.Profile) },
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PetBorder),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text("Ver perfil de mascota", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FeedingScreen(
    state: FeedingUiState,
    onTimeChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onEdit: (FeedingScheduleEntity) -> Unit,
    onDelete: (FeedingScheduleEntity) -> Unit,
    onCancel: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<FeedingScheduleEntity?>(null) }
    ContentCard(containerColor = Color(0xFFEAF5FC)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.WifiOff, contentDescription = null, tint = PetBlue, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Estado del equipo", style = MaterialTheme.typography.titleMedium, color = PetBlue)
                Text("La conexión con el dispensador todavía no está disponible. Estos horarios se guardan solo en este dispositivo.", style = MaterialTheme.typography.bodyMedium, color = PetText)
            }
        }
    }

    SectionHeading("Programación de comidas")
    if (state.isLoading) {
        CircularProgressIndicator(color = PetBlue)
    } else if (state.schedules.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Filled.AccessTime,
            title = "No hay horarios configurados",
            description = "Agrega un horario para guardarlo localmente. No activará el dispensador."
        )
    } else {
        state.schedules.forEach { schedule ->
            FeedingScheduleCard(
                schedule = schedule,
                onEdit = { onEdit(schedule) },
                onDelete = { pendingDelete = schedule }
            )
        }
    }

    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (state.editingId == null) "Agregar horario" else "Editar horario",
                style = MaterialTheme.typography.titleMedium,
                color = PetText
            )
            OutlinedTextField(
                value = state.time,
                onValueChange = onTimeChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hora (24 horas)") },
                placeholder = { Text("08:30") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
            )
            OutlinedTextField(
                value = state.amountGrams,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cantidad de alimento (gramos)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            state.errorMessage?.let { FeedbackText(it, isError = true) }
            state.noticeMessage?.let { FeedbackText(it) }
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) {
                Text(if (state.editingId == null) "Guardar horario" else "Guardar cambios")
            }
            if (state.editingId != null) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Cancelar edición")
                }
            }
        }
    }

    SectionHeading("Historial de alimentación")
    EmptyStateCard(
        title = "Aún no hay registros",
        description = "El historial estará disponible cuando el dispensador pueda registrar las comidas."
    )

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
private fun LearnScreen(
    state: LearnUiState,
    onQuestionChange: (String) -> Unit,
    onSendQuestion: () -> Unit,
    onRetry: () -> Unit
) {
    var selectedAnswer by rememberSaveable { mutableIntStateOf(-1) }
    SectionHeading("Pregunta a PetMin")
    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Resuelve tus dudas sobre el cuidado de perros y gatos reales.",
                style = MaterialTheme.typography.bodyLarge,
                color = PetSecondaryText
            )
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

    SectionHeading("Pregunta educativa")
    ContentCard(containerColor = Color(0xFFEAF5FC)) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Pregunta educativa", style = MaterialTheme.typography.labelLarge, color = PetBlue)
            Text(
                "¿Qué necesita una mascota para mantenerse hidratada?",
                style = MaterialTheme.typography.titleLarge,
                color = PetText,
                fontWeight = FontWeight.Bold
            )
            Text("Elige una opción para conversarla en familia.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            AnswerOption("Agua fresca y limpia", selectedAnswer == 0) { selectedAnswer = 0 }
            AnswerOption("Agua solo a la hora de comer", selectedAnswer == 1) { selectedAnswer = 1 }
            AnswerOption("No necesita agua todos los días", selectedAnswer == 2) { selectedAnswer = 2 }
        }
    }

    SectionHeading("Misiones para hacer juntos")
    MissionCard("Comprueba el agua", "Revisa el recipiente de tu mascota y cambia el agua si hace falta.")
    MissionCard("Un momento de juego", "Dedica un rato a jugar con tu mascota de una forma segura para ella.")
    MissionCard("Un espacio limpio", "Con ayuda de un adulto, revisa que su lugar de descanso esté limpio y cómodo.")
    Text(
        "Estas actividades son para cuidar a una mascota real. La selección de respuesta no se guarda ni se califica.",
        modifier = Modifier.padding(horizontal = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        color = PetSecondaryText
    )
}

@Composable
private fun AnswerOption(text: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(13.dp),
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
    onNameChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    if (state.isLoading) {
        CircularProgressIndicator(color = PetBlue)
    } else {
        if (state.profile == null) {
            EmptyStateCard(
                title = "Aún no has configurado tu mascota",
                description = "Ingresa sus datos para guardarlos en este dispositivo."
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

    SectionHeading(if (state.profile == null) "Información de la mascota" else "Editar información")
    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre") },
                singleLine = true
            )
            OutlinedTextField(
                value = state.species,
                onValueChange = onSpeciesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Especie") },
                placeholder = { Text("Por ejemplo: perro, gato") },
                singleLine = true
            )
            OutlinedTextField(
                value = state.age,
                onValueChange = onAgeChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Edad en años (opcional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            state.errorMessage?.let { FeedbackText(it, isError = true) }
            state.noticeMessage?.let { FeedbackText(it) }
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PetBlue)
            ) {
                Text(if (state.profile == null) "Guardar perfil" else "Guardar cambios")
            }
            if (state.profile != null) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Eliminar perfil")
                }
            }
        }
    }

    SectionHeading("Aprendizaje")
    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Retos y avances educativos", style = MaterialTheme.typography.titleMedium, color = PetText)
            Text("Aquí aparecerá el progreso cuando esa función esté disponible.", style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar perfil") },
            text = { Text("Se eliminará la información guardada de tu mascota en este dispositivo.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    confirmDelete = false
                }) { Text("Eliminar") }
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
    onDelete: () -> Unit
) {
    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(formatTime(schedule.timeMinutes), style = MaterialTheme.typography.titleLarge, color = PetBlue, fontWeight = FontWeight.Bold)
            Text("${schedule.amountGrams} g de alimento", style = MaterialTheme.typography.bodyLarge, color = PetText)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Editar") }
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Eliminar") }
            }
        }
    }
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
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, PetBorder),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun EmptyStateCard(icon: ImageVector? = null, title: String, description: String) {
    ContentCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            if (icon != null) Icon(icon, contentDescription = null, tint = PetCyan, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PetText)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
            }
        }
    }
}

@Composable
private fun MissionCard(title: String, description: String) {
    ContentCard {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PetText)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = PetSecondaryText)
        }
    }
}
