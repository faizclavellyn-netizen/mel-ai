package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val appCheckLock = Any()
@Volatile
private var appCheckInstalled = false

object AppCheckDiagnostics {
    @Volatile
    var mode: String = "unknown"
    @Volatile
    var siteKeyInfo: String = "not_checked"
    @Volatile
    var firstError: String? = null
    @Volatile
    var lastTokenLength: Int? = null

    fun formatThrowable(error: Throwable): String {
        val parts = mutableListOf<String>()
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 3) {
            val msg = current.localizedMessage?.trim().orEmpty()
            val label = current.javaClass.simpleName
            parts.add(if (msg.isNotEmpty()) "$label: $msg" else label)
            current = current.cause
            depth++
        }
        return parts.joinToString(" <- ")
    }

    fun summary(): String {
        val tokenPart = lastTokenLength?.let { "token=$it" } ?: "token=none"
        val errPart = firstError ?: "no_init_err"
        return "mode=$mode, key=$siteKeyInfo, $tokenPart, initErr=[$errPart]"
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    synchronized(appCheckLock) {
        if (appCheckInstalled) {
            return
        }
        try {
            val appContext = context.applicationContext
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }

            val firebaseApp = FirebaseApp.getInstance()
            val appCheck = FirebaseAppCheck.getInstance(firebaseApp)

            if (BuildConfig.DEBUG) {
                AppCheckDiagnostics.mode = "debug"
                AppCheckDiagnostics.siteKeyInfo = "n/a"
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                if (!debugToken.isNullOrEmpty()) {
                    val prefs = appContext.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX${firebaseApp.persistenceKey}",
                        Context.MODE_PRIVATE
                    )
                    // Synchronous commit() is required before DebugAppCheckProviderFactory reads it.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured.")
                } else {
                    Log.w(TAG, "No debug token found in launch Intent extra; using cached/generated debug secret.")
                }

                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                    /* isTokenAutoRefreshEnabled = */ true
                )
                appCheckInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else {
                AppCheckDiagnostics.mode = "release"
                val resId = appContext.resources.getIdentifier(
                    RECAPTCHA_SITE_KEY_RES,
                    "string",
                    appContext.packageName
                )
                if (resId != 0) {
                    val siteKey = appContext.getString(resId).trim()
                    if (siteKey.isNotBlank()) {
                        AppCheckDiagnostics.siteKeyInfo =
                            "ok(len=${siteKey.length},${siteKey.take(6)}..${siteKey.takeLast(4)})"
                        appCheck.installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                            /* isTokenAutoRefreshEnabled = */ true
                        )
                        appCheckInstalled = true
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                    } else {
                        AppCheckDiagnostics.siteKeyInfo = "blank"
                        Log.e(TAG, "recaptcha_site_key resource string is blank.")
                    }
                } else {
                    AppCheckDiagnostics.siteKeyInfo = "missing"
                    Log.e(TAG, "recaptcha_site_key string resource not found.")
                }
            }

            if (appCheckInstalled) {
                appCheck.addAppCheckListener { token ->
                    AppCheckDiagnostics.lastTokenLength = token.token.length
                    AppCheckDiagnostics.firstError = null
                }
                // Run one eager non-forced token fetch before Auth/Firestore start so any
                // root failure is captured before RetryManager switches to "Too many attempts.".
                appCheck.getAppCheckToken(false)
                    .addOnSuccessListener { result ->
                        AppCheckDiagnostics.lastTokenLength = result.token.length
                        AppCheckDiagnostics.firstError = null
                    }
                    .addOnFailureListener { error ->
                        val formatted = AppCheckDiagnostics.formatThrowable(error)
                        if (AppCheckDiagnostics.firstError == null) {
                            AppCheckDiagnostics.firstError = formatted
                        }
                        Log.w(TAG, "Initial App Check token check failed: $formatted", error)
                    }
            }
        } catch (e: Exception) {
            AppCheckDiagnostics.firstError = AppCheckDiagnostics.formatThrowable(e)
            Log.e(TAG, "Failed to initialize Firebase App Check", e)
        }
    }
}
