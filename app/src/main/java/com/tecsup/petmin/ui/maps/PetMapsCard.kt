package com.tecsup.petmin.ui.maps

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.ui.theme.PetBlue
import com.tecsup.petmin.ui.theme.PetBorder
import com.tecsup.petmin.ui.theme.PetLemon
import com.tecsup.petmin.ui.theme.PetMint
import com.tecsup.petmin.ui.theme.PetSecondaryText
import com.tecsup.petmin.ui.theme.PetSky
import com.tecsup.petmin.ui.theme.PetText
import com.tecsup.petmin.ui.theme.QuizCorrect

@Composable
fun PetMapsHomeCard() {
    val context = LocalContext.current
    val pulseTransition = rememberInfiniteTransition(label = "mapPinPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    val openMapsQuery: (String) -> Unit = { query ->
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        runCatching { context.startActivity(mapIntent) }
            .onFailure {
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
                )
                runCatching { context.startActivity(fallback) }
            }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { openMapsQuery("veterinarias y parques para perros cerca de mi") }
            .testTag("homePetMapsCard"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PetBlue.copy(alpha = 0.22f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val blockColor = Color(0xFFE2E8F0).copy(alpha = 0.65f)
                    drawRoundRect(blockColor, Offset(w * 0.04f, h * 0.08f), Size(w * 0.24f, h * 0.26f), CornerRadius(14f, 14f))
                    drawRoundRect(blockColor, Offset(w * 0.36f, h * 0.06f), Size(w * 0.28f, h * 0.22f), CornerRadius(14f, 14f))
                    drawRoundRect(blockColor, Offset(w * 0.05f, h * 0.66f), Size(w * 0.30f, h * 0.26f), CornerRadius(14f, 14f))

                    val parkColor = Color(0xFFCCFBF1)
                    drawRoundRect(parkColor, Offset(w * 0.70f, h * 0.10f), Size(w * 0.25f, h * 0.34f), CornerRadius(20f, 20f))
                    drawRoundRect(parkColor, Offset(w * 0.62f, h * 0.58f), Size(w * 0.32f, h * 0.34f), CornerRadius(20f, 20f))

                    drawLine(
                        color = Color(0xFFBAE6FD),
                        start = Offset(0f, h * 0.85f),
                        end = Offset(w * 0.45f, h * 0.45f),
                        strokeWidth = 18f
                    )

                    val roadBorder = Color(0xFFCBD5E1)
                    val roadFill = Color.White
                    drawLine(roadBorder, Offset(0f, h * 0.42f), Offset(w, h * 0.56f), strokeWidth = 18f)
                    drawLine(roadFill, Offset(0f, h * 0.42f), Offset(w, h * 0.56f), strokeWidth = 13f)

                    drawLine(roadBorder, Offset(w * 0.32f, 0f), Offset(w * 0.54f, h), strokeWidth = 16f)
                    drawLine(roadFill, Offset(w * 0.32f, 0f), Offset(w * 0.54f, h), strokeWidth = 11f)

                    drawLine(roadFill, Offset(w * 0.76f, 0f), Offset(w * 0.64f, h), strokeWidth = 9f)

                    drawLine(
                        color = PetBlue,
                        start = Offset(w * 0.50f, h * 0.50f),
                        end = Offset(w * 0.80f, h * 0.26f),
                        strokeWidth = 5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = PetBlue, modifier = Modifier.size(14.dp))
                            Text(
                                "PET MAPS · RADAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = PetBlue,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = PetMint,
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Text(
                            "Cerca de ti",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = QuizCorrect,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(modifier = Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((44 * pulseScale).dp)
                            .clip(CircleShape)
                            .background(PetBlue.copy(alpha = pulseAlpha))
                    )
                    Surface(
                        shape = CircleShape,
                        color = PetBlue,
                        border = BorderStroke(3.dp, Color.White),
                        shadowElevation = 5.dp
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 42.dp, end = 34.dp),
                    shape = CircleShape,
                    color = QuizCorrect,
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 2.dp
                ) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Park, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Explora lugares pet-friendly",
                        style = MaterialTheme.typography.titleMedium,
                        color = PetText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Abre rutas directas a veterinarias, parques y tiendas",
                        style = MaterialTheme.typography.bodySmall,
                        color = PetSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = PetBlue,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Abrir Pet Maps",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetMapQuickChip(
                    modifier = Modifier.weight(1f),
                    label = "Veterinarias",
                    icon = Icons.Filled.LocalHospital,
                    bgColor = PetSky
                ) { openMapsQuery("veterinaria cerca de mi") }

                PetMapQuickChip(
                    modifier = Modifier.weight(1f),
                    label = "Parques",
                    icon = Icons.Filled.Park,
                    bgColor = PetMint
                ) { openMapsQuery("parque para perros cerca de mi") }

                PetMapQuickChip(
                    modifier = Modifier.weight(1f),
                    label = "Tiendas",
                    icon = Icons.Filled.Storefront,
                    bgColor = PetLemon
                ) { openMapsQuery("pet shop tienda de mascotas cerca de mi") }
            }
        }
    }
}

@Composable
private fun PetMapQuickChip(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    bgColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, PetBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Icon(icon, contentDescription = null, tint = PetBlue, modifier = Modifier.size(15.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = PetText,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}