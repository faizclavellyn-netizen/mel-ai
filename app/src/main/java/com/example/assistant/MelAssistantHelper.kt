package com.example.assistant

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object MelAssistantHelper {
    const val EXTRA_PREVIEW_MODE = "extra_assistant_preview_mode"
    const val EXTRA_INITIAL_PROMPT = "extra_assistant_initial_prompt"

    fun isDefaultDigitalAssistant(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
                roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            ) {
                return true
            }
        }
        val assistantSetting = runCatching {
            Settings.Secure.getString(context.contentResolver, "assistant")
        }.getOrNull().orEmpty()
        if (assistantSetting.isBlank()) return false
        val component = ComponentName.unflattenFromString(assistantSetting)
        return component?.packageName == context.packageName ||
            assistantSetting.startsWith("${context.packageName}/")
    }

    fun hasRecordAudioPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openDigitalAssistantSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            } else {
                null
            },
            Intent(Settings.ACTION_SETTINGS)
        ).filterNotNull()

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val handled = intent.resolveActivity(context.packageManager) != null
            if (handled && runCatching { context.startActivity(intent) }.isSuccess) {
                return
            }
        }
    }

    fun launchAssistantOverlay(
        context: Context,
        previewMode: Boolean = false,
        initialPrompt: String? = null
    ) {
        val intent = Intent(context, MelAssistantActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(EXTRA_PREVIEW_MODE, previewMode)
            if (!initialPrompt.isNullOrBlank()) {
                putExtra(EXTRA_INITIAL_PROMPT, initialPrompt)
            }
        }
        runCatching { context.startActivity(intent) }
    }
}
