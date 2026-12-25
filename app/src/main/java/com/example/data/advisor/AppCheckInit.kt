package com.example.data.advisor

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val BRIDGE_PREFS_NAME = "appcheck_provider_bridge_prefs"
private const val KEY_HAS_INTENT_DEBUG_TOKEN = "has_registered_intent_debug_token"

internal enum class AppCheckProviderChoice {
    DEBUG_WITH_INTENT_TOKEN,
    DEBUG_CACHED_INTENT_TOKEN,
    RECAPTCHA_ENTERPRISE,
    DEBUG_FALLBACK,
    NONE
}

internal fun resolveAppCheckProviderChoice(
    isDebugBuild: Boolean,
    intentDebugToken: String?,
    hasCachedIntentDebugToken: Boolean,
    recaptchaSiteKey: String?
): AppCheckProviderChoice {
    val hasIntentToken = !intentDebugToken.isNullOrBlank()
    val hasRecaptchaKey = !recaptchaSiteKey.isNullOrBlank()
    return if (isDebugBuild) {
        when {
            hasIntentToken -> AppCheckProviderChoice.DEBUG_WITH_INTENT_TOKEN
            hasCachedIntentDebugToken -> AppCheckProviderChoice.DEBUG_CACHED_INTENT_TOKEN
            hasRecaptchaKey -> AppCheckProviderChoice.RECAPTCHA_ENTERPRISE
            else -> AppCheckProviderChoice.DEBUG_FALLBACK
        }
    } else {
        if (hasRecaptchaKey) AppCheckProviderChoice.RECAPTCHA_ENTERPRISE else AppCheckProviderChoice.NONE
    }
}

private val appCheckLock = Any()

@Volatile
private var appCheckInstalled = false

fun configureAppCheck(context: Context, intent: Intent?) = synchronized(appCheckLock) {
    try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            return@synchronized
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
        val bridgePrefs = appContext.getSharedPreferences(BRIDGE_PREFS_NAME, Context.MODE_PRIVATE)
        val hasCachedIntentToken = bridgePrefs.getBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, false)
        val siteKey = runCatching { appContext.getString(R.string.recaptcha_site_key) }
            .getOrNull()
            ?.trim()
            .orEmpty()

        val choice = resolveAppCheckProviderChoice(
            isDebugBuild = BuildConfig.DEBUG,
            intentDebugToken = debugToken,
            hasCachedIntentDebugToken = hasCachedIntentToken,
            recaptchaSiteKey = siteKey
        )

        when (choice) {
            AppCheckProviderChoice.DEBUG_WITH_INTENT_TOKEN -> {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val debugStorePrefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is mandatory before installing DebugAppCheckProviderFactory.
                debugStorePrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                bridgePrefs.edit()
                    .putBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed with registered intent token.")
            }

            AppCheckProviderChoice.DEBUG_CACHED_INTENT_TOKEN -> {
                if (!appCheckInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    appCheckInstalled = true
                    Log.d(TAG, "DebugAppCheckProviderFactory installed with cached registered token.")
                }
            }

            AppCheckProviderChoice.RECAPTCHA_ENTERPRISE -> {
                if (!appCheckInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckInstalled = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for real-device attestation.")
                }
            }

            AppCheckProviderChoice.DEBUG_FALLBACK -> {
                if (!appCheckInstalled) {
                    Log.w(TAG, "No debug token and no recaptcha_site_key; falling back to DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    appCheckInstalled = true
                }
            }

            AppCheckProviderChoice.NONE -> {
                Log.e(TAG, "recaptcha_site_key resource string is blank; App Check provider not installed.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

