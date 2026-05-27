package com.vimalchaudhary07.neurogenai

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.vimalchaudhary07.neurogenai.navigation.NeuroGenNavGraph
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.viewmodel.AuthViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ChatViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.JournalViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ModelSetupViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.MoodViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.WearableViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val modelSetupViewModel: ModelSetupViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()
    private val moodViewModel: MoodViewModel by viewModels()
    private val journalViewModel: JournalViewModel by viewModels()
    private val wearableViewModel: WearableViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeuroGenTheme {
                // No wrapping Scaffold here — each screen manages its own insets independently
                // via safeDrawingPadding() / navigationBarsPadding().
                // A global Scaffold here caused double-padding on MainScaffold (which has its
                // own Scaffold), forcing the layout engine to measure the entire NavGraph
                // twice and skipping 32+ frames on startup.
                NeuroGenNavGraph(
                    authViewModel = authViewModel,
                    modelSetupViewModel = modelSetupViewModel,
                    chatViewModel = chatViewModel,
                    moodViewModel = moodViewModel,
                    journalViewModel = journalViewModel,
                    wearableViewModel = wearableViewModel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}