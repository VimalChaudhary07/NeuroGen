package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatMessage
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatSession
import com.vimalchaudhary07.neurogenai.llm.MediaPipeLlmEngine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ChatRepository @Inject constructor(
    private val chatSessionDao: ChatSessionDao,
    private val chatMessageDao: ChatMessageDao,
    private val llmEngine: MediaPipeLlmEngine,
) {
    suspend fun startSession(): ChatSession {
        val now = System.currentTimeMillis()
        val session = ChatSession(
            id = UUID.randomUUID().toString(),
            startTime = now,
        )
        chatSessionDao.insert(session)
        return session
    }

    suspend fun endSession(sessionId: String, summary: String) {
        val session = chatSessionDao.getSessionById(sessionId) ?: return
        chatSessionDao.update(
            session.copy(
                endTime = System.currentTimeMillis(),
                summaryText = summary,
            ),
        )
    }

    fun getSessions(): Flow<List<ChatSession>> = chatSessionDao.getAllSessions()

    fun getMessages(sessionId: String): Flow<List<ChatMessage>> =
        chatMessageDao.getMessagesBySession(sessionId)

    suspend fun insertMessage(message: ChatMessage) = chatMessageDao.insert(message)

    fun generateResponse(prompt: String): Flow<String> = llmEngine.generateStream(prompt)

    fun cancelGeneration() = llmEngine.cancel()
}
