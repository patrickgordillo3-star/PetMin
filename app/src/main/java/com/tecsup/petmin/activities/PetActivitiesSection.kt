package com.tecsup.petmin.activities

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tecsup.petmin.data.FeedingCalendarPlanner
import com.tecsup.petmin.ui.theme.PetBackground
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetLemon
import com.tecsup.petmin.ui.theme.PetMint
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetSky
import com.tecsup.petmin.ui.theme.PetText
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class PetActivityType(val label: String, val defaultTitle: String) {
    PASEO("Paseo", "Pasear perro"),
    VACUNAS("Vacunas", "Control de vacunas"),
    JUGAR("Jugar", "Tiempo de juego"),
    VETERINARIO("Veterinario", "Cita con el veterinario"),
    BANO("Baño", "Baño y cepillado")
}

data class PetActivityItem(
    val id: Long,
    val type: PetActivityType,
    val title: String,
    val epochDay: Long,
    val hour24: Int,
    val minute: Int
)

@Composable
fun PetActivitiesSection(
    selectedDateEpochDay: Long? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var activities by remember { mutableStateOf(PetActivityStorage.load(context)) }
    var showNewActivityDialog by remember { mutableStateOf(false) }
    var showAllActivities by remember { mutableStateOf(false) }
    var canDrawOverlays by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeEpochDay = selectedDateEpochDay ?: FeedingCalendarPlanner.today()
    val visibleActivities = remember(activities, activeEpochDay, showAllActivities) {
        val sorted = activities.sortedWith(compareBy({ it.epochDay }, { it.hour24 }, { it.minute }))
        if (showAllActivities || selectedDateEpochDay == null) sorted
        else sorted.filter { it.epochDay == activeEpochDay }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Encabezado moderno de Actividades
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PetSky,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Pets,
                            contentDescription = null,
                            tint = PetBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "Actividades de mascota",
                        style = MaterialTheme.typography.titleMedium,
                        color = PetText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Agenda paseos, baños o citas y sincronízalas con Google Calendar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText
                    )
                }
            }
        }

        // Botón principal para abrir el modal moderno
        Button(
            onClick = { showNewActivityDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            shape = RoundedCornerShape(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PetBlue,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Nueva actividad de mascota", fontWeight = FontWeight.Bold)
        }

        // Filtro rápido si hay actividades guardadas
        if (activities.isNotEmpty() && selectedDateEpochDay != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showAllActivities) "Todas las actividades (${activities.size})"
                    else "Actividades del día (${visibleActivities.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = PetText,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { showAllActivities = !showAllActivities }) {
                    Text(
                        if (showAllActivities) "Ver solo este día" else "Ver todas (${activities.size})",
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Lista de actividades registradas
        visibleActivities.forEach { item ->
            ActivityItemCard(
                item = item,
                onSyncGoogleCalendar = {
                    openInGoogleCalendar(context, item)
                },
                onDelete = {
                    val updated = activities.filterNot { it.id == item.id }
                    activities = updated
                    PetActivityStorage.save(context, updated)
                }
            )
        }

        // Tarjeta de permiso flotante (conservada y estilizada en Material 3)
        if (!canDrawOverlays && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = PetLemon.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Activa el permiso flotante para ver el perrito en pantalla.",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = PetText,
                        fontWeight = FontWeight.Medium
                    )
                    Button(
                        onClick = {
                            val overlayIntent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(overlayIntent) }
                        },
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PetBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Activar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showNewActivityDialog) {
        ModernNewActivityDialog(
            initialEpochDay = activeEpochDay,
            onDismiss = { showNewActivityDialog = false },
            onSaveAndSync = { newActivity ->
                val updated = activities + newActivity
                activities = updated
                PetActivityStorage.save(context, updated)
                showNewActivityDialog = false
                openInGoogleCalendar(context, newActivity)
            }
        )
    }
}

@Composable
private fun ActivityItemCard(
    item: PetActivityItem,
    onSyncGoogleCalendar: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.75f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = PetMint) {
                        Text(
                            item.type.label,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(shape = CircleShape, color = PetSky) {
                        Text(
                            formatActivityTime12h(item.hour24, item.minute),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PetText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    FeedingCalendarPlanner.formatDate(item.epochDay)
                        .replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = PetSecondaryText
                )
            }

            Surface(
                shape = CircleShape,
                color = PetSky,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSyncGoogleCalendar)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.Event,
                        contentDescription = "Sincronizar en Google Calendar",
                        tint = PetBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Calendar",
                        style = MaterialTheme.typography.labelSmall,
                        color = PetBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Eliminar actividad",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ModernNewActivityDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onSaveAndSync: (PetActivityItem) -> Unit
) {
    var selectedType by remember { mutableStateOf(PetActivityType.PASEO) }
    var title by remember { mutableStateOf(PetActivityType.PASEO.defaultTitle) }
    var userEditedTitle by remember { mutableStateOf(false) }
    var selectedEpochDay by remember { mutableLongStateOf(initialEpochDay) }
    var hour24 by remember { mutableIntStateOf(8) }
    var minute by remember { mutableIntStateOf(0) }

    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        ModernAmPmTimePickerDialog(
            initialHour24 = hour24,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { newHour24, newMinute ->
                hour24 = newHour24
                minute = newMinute
                showTimePicker = false
            }
        )
    }

    if (showDatePicker) {
        ModernActivityDatePickerDialog(
            initialEpochDay = selectedEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = { newEpochDay ->
                selectedEpochDay = newEpochDay
                showDatePicker = false
            }
        )
    }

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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cabecera moderna
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PetSky,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Pets,
                                contentDescription = null,
                                tint = PetBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "CUIDADO Y RUTINA",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Nueva actividad de mascota",
                            style = MaterialTheme.typography.titleLarge,
                            color = PetText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Chips modernos de tipo de actividad
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Tipo de actividad",
                        style = MaterialTheme.typography.labelLarge,
                        color = PetText,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PetActivityType.entries.forEach { type ->
                            val isSelected = selectedType == type
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedType = type
                                    if (!userEditedTitle || title.isBlank()) {
                                        title = type.defaultTitle
                                    }
                                },
                                shape = CircleShape,
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        type.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = PetBackground,
                                    labelColor = PetText,
                                    selectedContainerColor = PetMint,
                                    selectedLabelColor = PetBlue,
                                    selectedLeadingIconColor = PetBlue
                                )
                            )
                        }
                    }
                }

                // Nombre de la actividad
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        userEditedTitle = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nombre de la actividad") },
                    placeholder = { Text("Ej. Pasear perro, Vacuna anual…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = PetBackground.copy(alpha = 0.45f),
                        focusedContainerColor = Color.White,
                        focusedBorderColor = PetBlue
                    )
                )

                // Selector moderno de Fecha y Hora AM/PM
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Fecha y hora (AM / PM)",
                        style = MaterialTheme.typography.labelLarge,
                        color = PetText,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, PetBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = PetBackground.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = PetBlue,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = FeedingCalendarPlanner.formatDate(selectedEpochDay)
                                .replaceFirstChar { it.uppercase() },
                            color = PetText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Cambiar",
                            style = MaterialTheme.typography.labelMedium,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, PetBlue.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = PetSky.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = PetBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Hora: ${formatActivityTime12h(hour24, minute)}",
                            color = PetText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "AM / PM",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Nota informativa de sincronización directa
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PetSky.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.OpenInNew,
                            contentDescription = null,
                            tint = PetBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Se abrirá Google Calendar directamente para confirmar día, mes y recordatorios.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetText
                        )
                    }
                }

                // Botones inferiores
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            "Cancelar",
                            color = PetSecondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim().ifEmpty { selectedType.defaultTitle }
                            onSaveAndSync(
                                PetActivityItem(
                                    id = System.currentTimeMillis(),
                                    type = selectedType,
                                    title = cleanTitle,
                                    epochDay = selectedEpochDay,
                                    hour24 = hour24,
                                    minute = minute
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PetBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            Icons.Filled.Event,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Guardar y sincronizar",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernAmPmTimePickerDialog(
    initialHour24: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour24: Int, minute: Int) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour24.coerceIn(0, 23),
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
                            "Hora de actividad (AM / PM)",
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
                        onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PetBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text("Aceptar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernActivityDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialEpochDay * 86_400_000L
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        colors = DatePickerDefaults.colors(containerColor = Color.White),
        confirmButton = {
            Button(
                onClick = {
                    val selectedMillis =
                        datePickerState.selectedDateMillis ?: (initialEpochDay * 86_400_000L)
                    onConfirm(Math.floorDiv(selectedMillis, 86_400_000L))
                },
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PetBlue,
                    contentColor = Color.White
                )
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
            colors = DatePickerDefaults.colors(
                containerColor = Color.White,
                titleContentColor = PetBlue,
                headlineContentColor = PetText,
                selectedDayContainerColor = PetBlue,
                selectedDayContentColor = Color.White,
                todayContentColor = PetBlue,
                todayDateBorderColor = PetBlue
            )
        )
    }
}

private fun formatActivityTime12h(hour24: Int, minute: Int): String {
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (hour24 % 12) {
        0 -> 12
        else -> hour24 % 12
    }
    return String.format(Locale.getDefault(), "%02d:%02d %s", hour12, minute, period)
}

private fun openInGoogleCalendar(context: Context, item: PetActivityItem) {
    val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = item.epochDay * 86_400_000L
    }
    val localStart = Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCalendar.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCalendar.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCalendar.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, item.hour24)
        set(Calendar.MINUTE, item.minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val startMillis = localStart.timeInMillis
    val endMillis = startMillis + 30 * 60_000L

    val baseInsertIntent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "🐾 ${item.type.label}: ${item.title}")
        putExtra(
            CalendarContract.Events.DESCRIPTION,
            "Actividad de mascota (${item.type.label}) programada en PetMin."
        )
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        putExtra(
            CalendarContract.Events.AVAILABILITY,
            CalendarContract.Events.AVAILABILITY_BUSY
        )
    }

    val googleCalendarIntent = Intent(baseInsertIntent).apply {
        setPackage("com.google.android.calendar")
    }

    try {
        context.startActivity(googleCalendarIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(baseInsertIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se encontró Google Calendar instalado en el dispositivo.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

private object PetActivityStorage {
    private const val PREFS_NAME = "petmin_pet_activities_prefs"
    private const val KEY_ITEMS = "activities_json"

    fun load(context: Context): List<PetActivityItem> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val typeName = obj.optString("type", PetActivityType.PASEO.name)
                    val type = PetActivityType.entries.firstOrNull { it.name == typeName }
                        ?: PetActivityType.PASEO
                    add(
                        PetActivityItem(
                            id = obj.getLong("id"),
                            type = type,
                            title = obj.getString("title"),
                            epochDay = obj.getLong("epochDay"),
                            hour24 = obj.getInt("hour24"),
                            minute = obj.getInt("minute")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<PetActivityItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("epochDay", item.epochDay)
                    put("hour24", item.hour24)
                    put("minute", item.minute)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, array.toString())
            .apply()
    }
}