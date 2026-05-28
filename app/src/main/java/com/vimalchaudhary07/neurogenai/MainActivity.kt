package com.vimalchaudhary07.neurogenai

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.vimalchaudhary07.neurogenai.startup.StartupState
import com.vimalchaudhary07.neurogenai.navigation.NeuroGenNavGraph
import com.vimalchaudhary07.neurogenai.ui.system.DatabaseRecoveryScreen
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
                val startupState by authViewModel.startupState.collectAsState()

                when (val state = startupState) {
                    is StartupState.Error -> {
                        val dbState by authViewModel.databaseState.collectAsState()
                        val errorType = if (dbState is com.vimalchaudhary07.neurogenai.data.room.DatabaseState.Error) {
                            (dbState as com.vimalchaudhary07.neurogenai.data.room.DatabaseState.Error).errorType
                        } else {
                            com.vimalchaudhary07.neurogenai.data.room.DatabaseErrorType.UNKNOWN
                        }

                        DatabaseRecoveryScreen(
                            errorMessage = state.message,
                            errorType = errorType,
                            onReset = { authViewModel.resetDatabase() },
                            onRetry = { authViewModel.retryDatabase() },
                            onRestore = { authViewModel.restoreBackup() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    else -> {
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
    }
}