package com.vimalchaudhary07.neurogenai.data.room

sealed class DatabaseState {
    object Uninitialized : DatabaseState()
    object Loading : DatabaseState()
    object Success : DatabaseState()
    data class Error(val errorType: DatabaseErrorType, val message: String) : DatabaseState()
}

enum class DatabaseErrorType {
    KEY_GEN_FAILED,
    DECRYPTION_FAILED,
    MIGRATION_FAILED,
    UNKNOWN
}
