package com.vimalchaudhary07.neurogenai.navigation

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.ui.home.MainScaffold
import com.vimalchaudhary07.neurogenai.ui.chat.ActiveChatScreen
import com.vimalchaudhary07.neurogenai.ui.chat.SessionSummaryScreen
import com.vimalchaudhary07.neurogenai.ui.insights.MoodEntryScreen
import com.vimalchaudhary07.neurogenai.ui.journal.JournalEntryScreen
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
    moodViewModel: IMoodViewModel,
    journalViewModel: IJournalViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    
    val authState by authViewModel.uiState.collectAsState()
    val configuredName = authState.userName.ifBlank { "User" }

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
                    authViewModel.setupProfile(name, tone)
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
        
        // Main App Scaffold (includes bottom navigation tabs: Talk, Insights, Exercises, Me)
        composable("home") {
            MainScaffold(
                chatViewModel = chatViewModel,
                authViewModel = authViewModel,
                moodViewModel = moodViewModel,
                journalViewModel = journalViewModel,
                userName = configuredName,
                onStartChat = {
                    navController.navigate("active_chat")
                },
                onSessionSelected = { sessionId ->
                    navController.navigate("active_chat")
                },
                onAddMoodClick = {
                    navController.navigate("mood_entry")
                },
                onAddJournalEntry = {
                    navController.navigate("journal_entry/new")
                },
                onSelectJournalEntry = { entryId ->
                    navController.navigate("journal_entry/$entryId")
                }
            )
        }

        // Fullscreen Active Chat Screen
        composable("active_chat") {
            ActiveChatScreen(
                viewModel = chatViewModel,
                onBack = {
                    navController.navigate("session_summary/current") {
                        popUpTo("active_chat") { inclusive = true }
                    }
                }
            )
        }

        // Fullscreen Session Summary Screen
        composable("session_summary/{sessionId}") { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId").orEmpty()
            SessionSummaryScreen(
                viewModel = chatViewModel,
                sessionId = sessionId,
                onSaveSession = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                onViewTranscript = {}
            )
        }

        // Fullscreen Mood Entry Screen
        composable("mood_entry") {
            MoodEntryScreen(
                viewModel = moodViewModel,
                onBack = {
                    navController.popBackStack()
                },
                onMoodLogged = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }

        // Fullscreen Journal Entry Screen
        composable("journal_entry/{entryId}") { backStackEntry ->
            val entryId = backStackEntry.arguments?.getString("entryId").orEmpty()
            JournalEntryScreen(
                viewModel = journalViewModel,
                chatViewModel = chatViewModel,
                entryId = entryId,
                onBack = {
                    navController.popBackStack()
                },
                onSave = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }
    }
}
