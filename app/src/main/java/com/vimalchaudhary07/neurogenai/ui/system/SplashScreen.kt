package com.vimalchaudhary07.neurogenai.ui.system

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    // Breathing scale animation
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    // Fade-in animation for elements
    var startFade by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(
        targetValue = if (startFade) 1f else 0f,
        animationSpec = tween(1000, easing = EaseInOutQuad),
        label = "fade"
    )

    LaunchedEffect(Unit) {
        startFade = true
        // Hold for 2.5 seconds, then transition to next screen
        delay(2500)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(alphaAnim)
        ) {
            Image(
                painter = painterResource(id = R.drawable.neurogen_logo),
                contentDescription = "NeuroGen Logo",
                modifier = Modifier
                    .size(160.dp)
                    .scale(scale)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "NeuroGen",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Personal Psychologist",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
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
