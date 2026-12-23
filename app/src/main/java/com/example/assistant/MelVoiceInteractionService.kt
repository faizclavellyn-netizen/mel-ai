package com.example.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionService
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/**
 * Official Android Digital Assistant service triggered when the user long-presses
 * the Power or Home button after choosing Mel AI as their Default Digital Assistant.
 */
class MelVoiceInteractionService : VoiceInteractionService()

class MelVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return MelVoiceInteractionSession(this)
    }
}

/**
 * Minimal RecognitionService declaration required by several Android OEMs
 * (including Samsung One UI) so Mel AI registers cleanly as a full Voice Assistant.
 */
class MelRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) = Unit
    override fun onCancel(listener: Callback?) = Unit
    override fun onStopListening(listener: Callback?) = Unit
}

private class MelVoiceInteractionSession(
    private val serviceContext: Context
) : VoiceInteractionSession(serviceContext) {

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        // Use startAssistantActivity (official VoiceInteractionSession API) so Android 10–16
        // does not block the floating Mel AI overlay under background-launch restrictions.
        val intent = Intent(serviceContext, MelAssistantActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MelAssistantHelper.EXTRA_PREVIEW_MODE, false)
        }
        val launched = runCatching {
            startAssistantActivity(intent)
        }.isSuccess
        if (!launched) {
            runCatching { serviceContext.startActivity(intent) }
        }
        finish()
    }
}
