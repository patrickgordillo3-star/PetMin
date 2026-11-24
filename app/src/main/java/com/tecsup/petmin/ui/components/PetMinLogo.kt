package com.tecsup.petmin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tecsup.petmin.R
import kotlin.math.roundToInt

/** Original supplied artwork. The compact lockup draws its symbol and wordmark without redrawing either. */
@Composable
fun PetMinLogo(modifier: Modifier = Modifier, horizontal: Boolean = false) {
    val description = stringResource(R.string.petmin_logo_description)
    if (!horizontal) {
        Image(painterResource(R.drawable.petmin_logo), description, modifier, contentScale = ContentScale.Fit)
        return
    }
    val logo = ImageBitmap.imageResource(R.drawable.petmin_logo)
    Canvas(modifier.background(Color.White, RoundedCornerShape(12.dp)).semantics { contentDescription = description }) {
        // Coordinates are normalized to the original square image, including the cyan paw in the wordmark.
        val scale = minOf(size.width / 188f, size.height / 56f)
        val startX = (size.width - 188 * scale) / 2
        val startY = (size.height - 56 * scale) / 2
        drawImage(logo,
            srcOffset = IntOffset((logo.width * .20f).roundToInt(), (logo.height * .11f).roundToInt()),
            srcSize = IntSize((logo.width * .61f).roundToInt(), (logo.height * .53f).roundToInt()),
            dstOffset = IntOffset((startX + 5 * scale).roundToInt(), (startY + 5 * scale).roundToInt()),
            dstSize = IntSize((52 * scale).roundToInt(), (45 * scale).roundToInt()))
        drawImage(logo,
            srcOffset = IntOffset((logo.width * .06f).roundToInt(), (logo.height * .645f).roundToInt()),
            srcSize = IntSize((logo.width * .88f).roundToInt(), (logo.height * .25f).roundToInt()),
            dstOffset = IntOffset((startX + 61 * scale).roundToInt(), (startY + 10 * scale).roundToInt()),
            dstSize = IntSize((122 * scale).roundToInt(), (35 * scale).roundToInt()))
    }
}
