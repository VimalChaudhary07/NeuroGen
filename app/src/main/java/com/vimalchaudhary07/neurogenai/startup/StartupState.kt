package com.vimalchaudhary07.neurogenai.startup

sealed class StartupState {
    object Initializing : StartupState()
    object CheckingDatabase : StartupState()
    object RecoveringDatabase : StartupState()
    object RestoringBackup : StartupState()
    object VerifyingRestore : StartupState()
    object DatabaseReady : StartupState()
    object AuthCheck : StartupState()
    object Ready : StartupState()
    data class Error(val message: String) : StartupState()
}
