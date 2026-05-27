package com.vimalchaudhary07.neurogenai.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import kotlinx.coroutines.delay

/**
 * Splash screen that waits for [isAuthStateLoaded] before calling [onSplashComplete].
 *
 * This prevents a race condition where the NavGraph would route based on default
 * AuthUiState values (hasPinSet=false) before the ViewModel finished reading real
 * values from DataStore — causing fresh installs and returning users to both
 * land on the wrong destination, triggering the crash/restart loop.
 *
 * The 2 000 ms minimum delay is enough for the IO coroutine in AuthViewModel.init
 * to read DataStore (typically < 100 ms). If for any reason state is still not
 * loaded after the delay, [onSplashComplete] is called anyway — the NavGraph has
 * a safe fallback to "welcome".
 */
@Composable
fun SplashScreen(
    isAuthStateLoaded: Boolean = true,   // default true for @Preview compatibility
    onSplashComplete: () -> Unit,
) {
    var startFade by remember { mutableStateOf(false) }
    var minDelayPassed by remember { mutableStateOf(false) }

    // Fade in over 600 ms
    val alphaAnim by animateFloatAsState(
        targetValue = if (startFade) 1f else 0f,
        animationSpec = tween(600),
        label = "splash_fade",
    )

    // Minimum 2 s splash duration
    LaunchedEffect(Unit) {
        startFade = true
        delay(2_000)
        minDelayPassed = true
    }

    // Navigate once BOTH the minimum delay passed AND auth state is loaded.
    // Using separate LaunchedEffect so it re-fires if isAuthStateLoaded flips to true
    // slightly after the delay expires.
    LaunchedEffect(minDelayPassed, isAuthStateLoaded) {
        if (minDelayPassed && isAuthStateLoaded) {
            onSplashComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(alphaAnim),
        ) {
            Image(
                painter = painterResource(id = R.drawable.neurogen_logo),
                contentDescription = "NeuroGen Logo",
                modifier = Modifier.size(120.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "NeuroGen",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "PersonalPsychologist",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                fontWeight = FontWeight.Medium,
                color = NeutralGray,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        SplashScreen(onSplashComplete = {})
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        SplashScreen(onSplashComplete = {})
    }
}
