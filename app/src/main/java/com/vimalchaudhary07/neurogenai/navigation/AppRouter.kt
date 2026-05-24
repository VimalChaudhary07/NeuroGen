package com.vimalchaudhary07.neurogenai.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.ui.chat.ActiveChatScreen
import com.vimalchaudhary07.neurogenai.ui.chat.SessionHomeScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.ModelSelectionScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.PrivacyPledgeScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.SetupProfileScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.WelcomeScreen
import com.vimalchaudhary07.neurogenai.ui.system.BiometricLockScreen
import com.vimalchaudhary07.neurogenai.ui.system.SplashScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface Screen {
    data object Splash : Screen
    data object Welcome : Screen
    data object PrivacyPledge : Screen
    data object SetupProfile : Screen
    data object ModelSelection : Screen
    data object SessionHome : Screen
    data object ActiveChat : Screen
}

class AppRouter(initialScreen: Screen = Screen.Splash) {
    private val _currentScreen = MutableStateFlow(initialScreen)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val backStack = mutableListOf<Screen>()

    fun navigateTo(screen: Screen) {
        backStack.add(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun goBack(): Boolean {
        if (backStack.isNotEmpty()) {
            _currentScreen.value = backStack.removeAt(backStack.size - 1)
            return true
        }
        return false
    }
}

@Composable
fun AppNavigation(
    router: AppRouter,
    authViewModel: IAuthViewModel,
    modelSetupViewModel: IModelSetupViewModel,
    chatViewModel: IChatViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by router.currentScreen.collectAsState()

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            fadeIn(animationSpec = tween(300, easing = EaseInOutCubic)) togetherWith
                    fadeOut(animationSpec = tween(300, easing = EaseInOutCubic))
        },
        label = "screen_transition",
        modifier = modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            Screen.Splash -> {
                SplashScreen(
                    onSplashComplete = {
                        router.navigateTo(Screen.Welcome)
                    }
                )
            }
            Screen.Welcome -> {
                WelcomeScreen(
                    onBeginClicked = {
                        router.navigateTo(Screen.PrivacyPledge)
                    }
                )
            }
            Screen.PrivacyPledge -> {
                PrivacyPledgeScreen(
                    onPledgeAccepted = {
                        router.navigateTo(Screen.SetupProfile)
                    }
                )
            }
            Screen.SetupProfile -> {
                SetupProfileScreen(
                    onProfileSetupComplete = { name, tone, avatarColor ->
                        router.navigateTo(Screen.ModelSelection)
                    }
                )
            }
            Screen.ModelSelection -> {
                ModelSelectionScreen(
                    viewModel = modelSetupViewModel,
                    onSetupComplete = {
                        router.navigateTo(Screen.SessionHome)
                    }
                )
            }
            Screen.SessionHome -> {
                SessionHomeScreen(
                    viewModel = chatViewModel,
                    onStartChat = {
                        router.navigateTo(Screen.ActiveChat)
                    },
                    onSessionSelected = {
                        router.navigateTo(Screen.ActiveChat)
                    }
                )
            }
            Screen.ActiveChat -> {
                ActiveChatScreen(
                    viewModel = chatViewModel,
                    onBack = {
                        if (!router.goBack()) {
                            router.navigateTo(Screen.SessionHome)
                        }
                    }
                )
            }
        }
    }
}
