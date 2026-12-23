package com.example.assistant

import android.os.Bundle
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

private class MelVoiceInteractionSession(
    private val serviceContext: android.content.Context
) : VoiceInteractionSession(serviceContext) {

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        // Launch our translucent Fluid Glass Compose overlay immediately and collapse empty session chrome.
        MelAssistantHelper.launchAssistantOverlay(serviceContext, previewMode = false)
        hide()
    }
}
