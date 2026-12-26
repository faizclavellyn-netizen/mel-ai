package com.example.core

import android.content.Context

enum class MelVoiceGender(val label: String) {
    FEMALE("Wanita"),
    MALE("Pria")
}

data class MelVoiceOption(
    val id: String,
    val displayName: String,
    val geminiVoiceName: String,
    val gender: MelVoiceGender,
    val characterDesc: String,
    val sampleGreeting: String
)

object MelVoicePrefs {
    private const val PREFS_NAME = "mel_voice_prefs"
    private const val KEY_SELECTED_VOICE_ID = "selected_voice_id"

    val AVAILABLE_VOICES: List<MelVoiceOption> = listOf(
        MelVoiceOption(
            id = "kirana",
            displayName = "Kirana",
            geminiVoiceName = "Kore",
            gender = MelVoiceGender.FEMALE,
            characterDesc = "Jernih, hangat & percaya diri",
            sampleGreeting = "Halo, aku Kirana. Aku siap menemani dan membacakan jawaban dari Mel AI dengan jelas untukmu."
        ),
        MelVoiceOption(
            id = "nadia",
            displayName = "Nadia",
            geminiVoiceName = "Aoede",
            gender = MelVoiceGender.FEMALE,
            characterDesc = "Lembut, ramah & natural",
            sampleGreeting = "Hai! Aku Nadia. Senang sekali bisa membacakan penjelasan dan ide terbaik dari Mel AI untukmu."
        ),
        MelVoiceOption(
            id = "raka",
            displayName = "Raka",
            geminiVoiceName = "Charon",
            gender = MelVoiceGender.MALE,
            characterDesc = "Tenang, dalam & berwibawa",
            sampleGreeting = "Halo, saya Raka. Saya akan membacakan jawaban dari Mel AI dengan nada tenang dan terstruktur."
        ),
        MelVoiceOption(
            id = "bima",
            displayName = "Bima",
            geminiVoiceName = "Puck",
            gender = MelVoiceGender.MALE,
            characterDesc = "Energik, ringan & bersahabat",
            sampleGreeting = "Halo, aku Bima! Yuk kita dengarkan jawaban seru dan praktis dari Mel AI bareng-bareng."
        )
    )

    val DEFAULT_VOICE: MelVoiceOption = AVAILABLE_VOICES.first()

    fun getSelectedVoiceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_SELECTED_VOICE_ID, DEFAULT_VOICE.id).orEmpty()
        return if (AVAILABLE_VOICES.any { it.id == saved }) saved else DEFAULT_VOICE.id
    }

    fun getSelectedVoice(context: Context): MelVoiceOption {
        val id = getSelectedVoiceId(context)
        return findById(id)
    }

    fun findById(id: String): MelVoiceOption =
        AVAILABLE_VOICES.firstOrNull { it.id == id } ?: DEFAULT_VOICE

    fun saveSelectedVoice(context: Context, voiceId: String) {
        val validId = findById(voiceId).id
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_VOICE_ID, validId)
            .apply()
    }
}
