package com.tecsup.petmin.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tecsup.petmin.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** UI-only introduction; saved across activity recreation and paused in the background. */
@Composable
fun PetMinWelcome(skip: Boolean = false, content: @Composable () -> Unit) {
    var finished by rememberSaveable { mutableStateOf(skip) }
    var elapsedNanos by rememberSaveable { mutableLongStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(skip, lifecycle) {
        if (skip) finished = true
        if (!finished) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var previousTick: Long? = null
                while (elapsedNanos < WelcomeAnimationTiming.DURATION_NANOS) {
                    withFrameNanos { tick ->
                        previousTick?.let { elapsedNanos += (tick - it).coerceAtLeast(0) }
                        previousTick = tick
                    }
                }
                finished = true
            }
        }
    }

    if (finished || skip) {
        content()
    } else {
        val resources = LocalResources.current
        val frames = remember(resources) {
            val frameArray = resources.obtainTypedArray(R.array.petmin_welcome_frames)
            try {
                IntArray(frameArray.length()) { frameArray.getResourceId(it, 0) }
            } finally {
                frameArray.recycle()
            }
        }
        // Keep only a few decoded frames (~3 MiB), and decode away from the UI thread.
        val cache = remember { LruCache<Int, ImageBitmap>(4) }
        val frameResource = frames[WelcomeAnimationTiming.frameAt(elapsedNanos)]
        val bitmap by produceState<ImageBitmap?>(null, resources, frameResource) {
            value = withContext(Dispatchers.Default) {
                cache.get(frameResource) ?: BitmapFactory.decodeResource(resources, frameResource)
                    .asImageBitmap().also { cache.put(frameResource, it) }
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize().testTag("petminWelcome"),
            color = Color(0xFFF4FAFF)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(
                        Color(0xFFECF8FF), Color(0xFFF8FCFF), Color(0xFFE6F6FC)
                    )))
                    .safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PetMinLogo(Modifier.widthIn(max = 224.dp).fillMaxWidth().height(64.dp), horizontal = true)
                Spacer(Modifier.height(12.dp))
                val imageModifier = Modifier.fillMaxSize()
                val description = stringResource(R.string.welcome_character)
                Box(Modifier.weight(1f, fill = false).widthIn(max = 384.dp)
                    .fillMaxWidth().aspectRatio(384f / 512f)) {
                    Canvas(Modifier.matchParentSize()) {
                        // A diffuse contact shadow grounds the paws without a visible
                        // rectangular image background or a sticker-like outline.
                        val contact = Offset(size.width * .5f, size.height * .965f)
                        val radius = size.width * .31f
                        scale(scaleX = 1f, scaleY = .12f, pivot = contact) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFF24566B).copy(alpha = .18f), Color.Transparent),
                                    center = contact, radius = radius
                                ), radius = radius, center = contact
                            )
                        }
                    }
                    bitmap?.let { decodedFrame ->
                        Image(decodedFrame, description, imageModifier, contentScale = ContentScale.Fit)
                    } ?: Image(painterResource(frames.first()), description, imageModifier, contentScale = ContentScale.Fit)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.welcome_message),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
