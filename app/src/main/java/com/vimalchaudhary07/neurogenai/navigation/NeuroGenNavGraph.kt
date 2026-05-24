package com.vimalchaudhary07.neurogenai.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.ui.chat.SessionHomeScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.ModelSelectionScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.PrivacyPledgeScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.SetupProfileScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.SecuritySetupScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.WelcomeScreen
import com.vimalchaudhary07.neurogenai.ui.system.BiometricLockScreen
import com.vimalchaudhary07.neurogenai.ui.splash.SplashScreen

@Composable
fun NeuroGenNavGraph(
    authViewModel: IAuthViewModel,
    modelSetupViewModel: IModelSetupViewModel,
    chatViewModel: IChatViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    var configuredName by remember { mutableStateOf("Vimal") }

    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = modifier
    ) {
        composable("splash") {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate("lock") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        
        composable("lock") {
            BiometricLockScreen(
                viewModel = authViewModel,
                userName = configuredName,
                onUnlocked = {
                    // Check if PIN has been set up yet. If not, go to onboarding, else home!
                    val hasPin = authViewModel.authUiState.value.hasPinSet
                    if (!hasPin) {
                        navController.navigate("welcome") {
                            popUpTo("lock") { inclusive = true }
                        }
                    } else {
                        navController.navigate("home") {
                            popUpTo("lock") { inclusive = true }
                        }
                    }
                }
            )
        }
        
        composable("welcome") {
            WelcomeScreen(
                onBeginClicked = {
                    navController.navigate("privacy_pledge")
                }
            )
        }
        
        composable("privacy_pledge") {
            PrivacyPledgeScreen(
                onBack = {
                    navController.popBackStack()
                },
                onPledgeAccepted = {
                    navController.navigate("setup_profile")
                }
            )
        }
        
        composable("setup_profile") {
            SetupProfileScreen(
                onProfileSetupComplete = { name, tone ->
                    configuredName = name
                    navController.navigate("security_setup")
                }
            )
        }
        
        composable("security_setup") {
            SecuritySetupScreen(
                onSecuritySetupComplete = { pin, useBiometric ->
                    if (pin != null) {
                        authViewModel.setupPin(pin)
                    }
                    authViewModel.setupBiometric(useBiometric)
                    navController.navigate("model_selection")
                }
            )
        }
        
        composable("model_selection") {
            ModelSelectionScreen(
                viewModel = modelSetupViewModel,
                onSetupComplete = {
                    navController.navigate("home") {
                        popUpTo("welcome") { inclusive = true }
                    }
                }
            )
        }
        
        composable("home") {
            SessionHomeScreen(
                viewModel = chatViewModel,
                userName = configuredName,
                onStartChat = {
                    // In phase 1 we just redirect or navigate. In future sessions, ActiveChat is shown.
                },
                onSessionSelected = {
                    // Navigates in Phase 2
                }
            )
        }
    }
}
