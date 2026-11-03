package com.tecsup.petmin.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.tecsup.petmin.R

enum class DogMood { Neutral, Happy, Sad }

/** Reusable illustrated PetMin mascot with a consistent appearance and expression. */
@Composable
fun PetDog(modifier: Modifier = Modifier, mood: DogMood = DogMood.Neutral) {
    @DrawableRes val image = when (mood) {
        DogMood.Happy -> R.drawable.pet_dog_happy
        DogMood.Sad -> R.drawable.pet_dog_sad
        DogMood.Neutral -> R.drawable.pet_dog_neutral
    }
    Image(
        painter = painterResource(image),
        contentDescription = when (mood) {
            DogMood.Happy -> "Perrito PetMin feliz"
            DogMood.Sad -> "Perrito PetMin preocupado"
            DogMood.Neutral -> "Perrito PetMin atento"
        },
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}
