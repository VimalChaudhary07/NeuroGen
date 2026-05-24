package com.vimalchaudhary07.neurogenai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.navigation.AppNavigation
import com.vimalchaudhary07.neurogenai.navigation.AppRouter
import com.vimalchaudhary07.neurogenai.navigation.Screen
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.system.BiometricLockScreen
import com.vimalchaudhary07.neurogenai.ui.util.MockAuthViewModel
import com.vimalchaudhary07.neurogenai.ui.util.MockChatViewModel
import com.vimalchaudhary07.neurogenai.ui.util.MockModelSetupViewModel
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val router = remember { AppRouter(Screen.Splash) }
            val authViewModel = remember { MockAuthViewModel() }
            val modelSetupViewModel = remember { MockModelSetupViewModel() }
            val chatViewModel = remember { MockChatViewModel() }
            
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val currentScreen by router.currentScreen.collectAsStateWithLifecycle()

            NeuroGenTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        AppNavigation(
                            router = router,
                            authViewModel = authViewModel,
                            modelSetupViewModel = modelSetupViewModel,
                            chatViewModel = chatViewModel
                        )
                        
                        // Global Biometric Lock Overlay
                        // Only overlays when locked AND outside onboarding screens
                        if (authState.isLocked && 
                            currentScreen != Screen.Splash && 
                            currentScreen != Screen.Welcome && 
                            currentScreen != Screen.PrivacyPledge && 
                            currentScreen != Screen.SetupProfile && 
                            currentScreen != Screen.ModelSelection) {
                            
                            BiometricLockScreen(
                                viewModel = authViewModel,
                                onUnlocked = {}
                            )
                        }
                    }
                }
            }
        }
    }
}