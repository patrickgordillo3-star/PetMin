package com.tecsup.petmin.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tecsup.petmin.R
import kotlinx.coroutines.delay

private val welcomeFrames = intArrayOf(
    R.drawable.petmin_bienvenida_01, R.drawable.petmin_bienvenida_02,
    R.drawable.petmin_bienvenida_03, R.drawable.petmin_bienvenida_04,
    R.drawable.petmin_bienvenida_05, R.drawable.petmin_bienvenida_06,
    R.drawable.petmin_bienvenida_03, R.drawable.petmin_bienvenida_04,
    R.drawable.petmin_bienvenida_06, R.drawable.petmin_bienvenida_07,
    R.drawable.petmin_bienvenida_08
)
private val welcomeDurations = longArrayOf(600, 140, 180, 180, 140, 180, 180, 180, 180, 140, 700)

/** UI-only introduction; saved across activity recreation and paused in the background. */
@Composable
fun PetMinWelcome(skip: Boolean = false, content: @Composable () -> Unit) {
    var finished by rememberSaveable { mutableStateOf(skip) }
    var frame by rememberSaveable { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(skip, lifecycle) {
        if (skip) finished = true
        if (!finished) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (frame < welcomeFrames.size) {
                    delay(welcomeDurations[frame])
                    frame++
                }
                finished = true
            }
        }
    }

    if (finished || skip) {
        content()
    } else {
        Surface(
            modifier = Modifier.fillMaxSize().testTag("petminWelcome"),
            color = Color(0xFFECFAFD)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Image(
                    painterResource(welcomeFrames[frame.coerceAtMost(welcomeFrames.lastIndex)]),
                    contentDescription = stringResource(R.string.welcome_character),
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 384.dp).fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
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
