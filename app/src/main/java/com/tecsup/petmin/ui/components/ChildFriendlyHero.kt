package com.tecsup.petmin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Keeps the reading area clear on small phones and with enlarged system text. */
@Composable
fun ChildFriendlyHero(title: String, description: String, tint: Color, mood: DogMood = DogMood.Happy) {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = tint),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .12f))
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(20.dp)) {
            val stacked = maxWidth < 290.dp || LocalDensity.current.fontScale > 1.2f
            val words: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text(description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    words()
                    PetDog(Modifier.align(Alignment.End).size(80.dp), mood)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { words() }
                    Surface(shape = RoundedCornerShape(28.dp), color = Color.White.copy(alpha = .65f)) {
                        PetDog(Modifier.size(96.dp).padding(4.dp), mood)
                    }
                }
            }
        }
    }
}
