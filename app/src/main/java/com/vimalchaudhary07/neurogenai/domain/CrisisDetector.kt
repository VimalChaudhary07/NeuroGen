package com.vimalchaudhary07.neurogenai.domain

object CrisisDetector {
    private val keywords = setOf(
        "kill myself",
        "want to die",
        "end my life",
        "suicide",
        "self harm",
        "hurt myself",
        "can't go on",
        "no reason to live",
        "overdose",
        "not worth living",
        "better off dead",
        "end it all",
        "disappear forever",
        "don't want to be here",
        "life is not worth",
        "end the pain",
    )

    fun detect(text: String): Boolean =
        keywords.any { keyword -> text.lowercase().contains(keyword) }
}
