package com.vimalchaudhary07.neurogenai.llm

import com.vimalchaudhary07.neurogenai.model.UiMessage

object PromptBuilder {
    private const val MAX_HISTORY_EXCHANGES = 8

    fun build(
        systemPrompt: String,
        userName: String,
        sessionNumber: Int,
        firstSessionDate: String,
        messages: List<UiMessage>,
        moodContext: String = "",
        wearableContext: String = "",
        timeContext: String = "",
    ): String {
        val filledPrompt = systemPrompt
            .replace("{USER_NAME}", userName)
            .replace("{SESSION_NUMBER}", sessionNumber.toString())
            .replace("{FIRST_SESSION_DATE}", firstSessionDate)
            .replace("{MOOD_CONTEXT}", moodContext.ifEmpty { "No mood data yet" })
            .replace("{WEARABLE_CONTEXT}", wearableContext.ifEmpty { "No wearable connected" })
            .replace("{TIME_CONTEXT}", timeContext.ifEmpty { "Current local time unavailable" })

        val recentMessages = messages.takeLast(MAX_HISTORY_EXCHANGES * 2)
        val history = recentMessages.joinToString(separator = "\n") { message ->
            if (message.role == "user") {
                "User: ${message.content}"
            } else {
                "NeuroGen: ${message.content}"
            }
        }

        return "$filledPrompt\n\nConversation:\n$history\nNeuroGen:"
    }
}
