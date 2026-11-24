package com.tecsup.petmin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.data.VisualPortion
import kotlin.math.roundToInt
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualPortionSelector(level: Int?, onChange: (Int) -> Unit, enabled: Boolean = true, title: String = "Cantidad a ojo") {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        VisualPortionPlate(level, Modifier.fillMaxWidth().height(145.dp).testTag("portionPlate"))
        Text("Desliza para ajustar la porción y el tiempo de apertura del servo.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(25 to "Poca", 50 to "Media", 100 to "Mucha").forEach { (value, title) ->
                FilterChip(
                    selected = level != null && VisualPortion.label(level) == title,
                    onClick = { onChange(value) },
                    enabled = enabled,
                    label = { Text(title) },
                    modifier = Modifier.weight(1f).testTag("portion$title")
                )
            }
        }
        Text(level?.let { "Porción ${VisualPortion.label(it).lowercase()} · ajuste fino $it" }
            ?: "Elige una porción para comenzar", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = (level ?: 50).toFloat(), onValueChange = { onChange(it.roundToInt()) },
            valueRange = 1f..100f, enabled = enabled, modifier = Modifier.testTag("portionSlider"),
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color(0xFFD9F0F6)
            ),
            thumb = {
                Surface(
                    modifier = Modifier.size(30.dp).testTag("portionThumb"),
                    shape = CircleShape,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    border = BorderStroke(3.dp, Color.White), shadowElevation = if (enabled) 4.dp else 0.dp
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(6.dp).background(Color.White.copy(alpha = .95f), CircleShape))
                    }
                }
            }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Menos", style = MaterialTheme.typography.labelMedium)
            Text("Más", style = MaterialTheme.typography.labelMedium)
        }
        Text("El dibujo es orientativo. Ajusta la salida observando el plato con una persona adulta; el nivel no equivale a gramos ni es una recomendación de ración.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Illustrative shading of the stored setting, independent of device telemetry and food weight. */
@Composable
fun VisualPortionPlate(level: Int?, modifier: Modifier = Modifier) {
    val fraction = (level ?: 0).coerceIn(0, 100) / 100f
    Canvas(modifier.semantics {
        contentDescription = "Plato de mascota con huellita y sombreado de croquetas. No representa una medición."
        stateDescription = level?.let { "${VisualPortion.label(it)} · ajuste $it" } ?: "Sin porción seleccionada"
    }) {
        val width = minOf(size.width * .86f, size.height * 1.55f)
        val height = width * .46f
        val left = (size.width - width) / 2
        val top = (size.height - height * 1.34f) / 2
        drawOval(Color(0x22226D7A), Offset(left + width * .03f, top + height * .97f), Size(width * .94f, height * .38f))
        // A flared front and non-slip base distinguish the pet bowl from a dinner plate.
        val body = Path().apply {
            moveTo(left + width * .06f, top + height * .49f)
            lineTo(left + width * .94f, top + height * .49f)
            lineTo(left + width, top + height * 1.12f)
            cubicTo(left + width * .92f, top + height * 1.42f,
                left + width * .08f, top + height * 1.42f, left, top + height * 1.12f)
            close()
        }
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFF8AD6E4), Color(0xFF2999B1)),
            startY = top + height * .5f, endY = top + height * 1.4f))
        drawArc(Color(0xFF257A8F), 0f, 180f, false,
            Offset(left + width * .015f, top + height * .87f), Size(width * .97f, height * .43f),
            style = Stroke(width * .025f))
        val paw = Offset(left + width * .5f, top + height * 1.1f)
        drawOval(Color(0xFFF0FBFD), paw - Offset(width * .045f, height * .025f), Size(width * .09f, height * .11f))
        listOf(-.065f to -.04f, -.025f to -.105f, .025f to -.105f, .065f to -.04f).forEach { (x, y) ->
            drawOval(Color(0xFFF0FBFD), paw + Offset(width * (x - .015f), height * (y - .025f)),
                Size(width * .03f, height * .055f))
        }
        drawOval(Brush.verticalGradient(listOf(Color(0xFFF1FCFF), Color(0xFF8DD5E4))),
            Offset(left, top), Size(width, height))
        drawOval(Color(0xFF68BACC), Offset(left, top), Size(width, height), style = Stroke(1.5.dp.toPx()))
        val innerLeft = left + width * .12f
        val innerTop = top + height * .16f
        val innerWidth = width * .76f
        val innerHeight = height * .68f
        val interior = Rect(innerLeft, innerTop, innerLeft + innerWidth, innerTop + innerHeight)
        drawOval(Color(0xFFF9FEFF), interior.topLeft, interior.size)
        val plateClip = Path().apply { addOval(interior) }
        clipPath(plateClip) {
            if (fraction > 0f) {
                val surfaceY = innerTop + innerHeight * (1 - fraction)
                val curve = innerHeight * .045f * sin(PI * fraction).toFloat()
                val surface = Path().apply {
                    moveTo(innerLeft, surfaceY)
                    cubicTo(innerLeft + innerWidth * .32f, surfaceY - curve,
                        innerLeft + innerWidth * .68f, surfaceY + curve, innerLeft + innerWidth, surfaceY)
                }
                val shading = Path().apply {
                    addPath(surface)
                    lineTo(interior.right, interior.bottom)
                    lineTo(interior.left, interior.bottom)
                    close()
                }
                clipPath(shading) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFFD7A66A), Color(0xFFAA713C), Color(0xFF704324)),
                            startY = innerTop, endY = interior.bottom),
                        interior.topLeft, interior.size
                    )
                    drawRect(
                        Brush.radialGradient(listOf(Color(0xFFFFD69D).copy(alpha = .25f), Color.Transparent),
                            center = Offset(innerLeft + innerWidth * .28f, innerTop + innerHeight * .25f),
                            radius = innerWidth * .7f),
                        interior.topLeft, interior.size
                    )
                    // Fixed texture, clipped by the selected fill: decorative kibble, never a count or weight.
                    for (row in 0..8) for (column in 0..12) {
                        val x = innerLeft + innerWidth * (column + if (row % 2 == 0) .25f else .75f) / 13f
                        val y = innerTop + innerHeight * (row + .5f) / 9f
                        val kibbleSize = Size(innerWidth * .045f, innerHeight * .055f)
                        drawOval(Color(0xFF603A21).copy(alpha = .45f), Offset(x, y), kibbleSize)
                        drawOval(Color(0xFFE3B77D).copy(alpha = .7f),
                            Offset(x, y), Size(kibbleSize.width * .7f, kibbleSize.height * .48f))
                    }
                }
                drawPath(surface, Color(0xFFEAC28D), style = Stroke(1.dp.toPx()))
            }
        }
        drawOval(Color(0xFF9FCED8), interior.topLeft, interior.size, style = Stroke(1.dp.toPx()))
    }
}
