package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessage)

    @Query("SELECT * FROM chat_message WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesBySession(sessionId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_message WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessagesBySessionOnce(sessionId: String): List<ChatMessage>

    @Query("UPDATE chat_message SET isSavedQuote = :isSavedQuote WHERE id = :messageId")
    suspend fun updateSavedQuote(messageId: String, isSavedQuote: Boolean)

    @Query("SELECT COUNT(*) FROM chat_message WHERE sessionId = :sessionId")
    suspend fun countMessages(sessionId: String): Int

    @Query("SELECT * FROM chat_message")
    suspend fun getAllMessagesOnce(): List<ChatMessage>
}
