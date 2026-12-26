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
import java.util.UUID
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val BRIDGE_PREFS_NAME = "appcheck_provider_bridge_prefs"
private const val KEY_HAS_INTENT_DEBUG_TOKEN = "has_registered_intent_debug_token"
private const val KEY_CUSTOM_USER_DEBUG_TOKEN = "custom_user_appcheck_debug_token"
private const val KEY_DEVICE_LOCAL_DEBUG_UUID = "device_local_appcheck_debug_uuid"

private val UUID_TOKEN_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

internal enum class AppCheckProviderChoice {
    DEBUG_WITH_INTENT_TOKEN,
    DEBUG_WITH_USER_TOKEN,
    DEBUG_CACHED_INTENT_TOKEN,
    RECAPTCHA_ENTERPRISE,
    DEBUG_FALLBACK,
    NONE
}

internal fun isValidAppCheckDebugTokenFormat(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    return UUID_TOKEN_REGEX.matches(trimmed)
}

internal fun resolveAppCheckProviderChoice(
    isDebugBuild: Boolean,
    intentDebugToken: String?,
    customUserDebugToken: String? = null,
    hasCachedIntentDebugToken: Boolean,
    recaptchaSiteKey: String?
): AppCheckProviderChoice {
    val hasIntentToken = !intentDebugToken.isNullOrBlank()
    val hasUserToken = isValidAppCheckDebugTokenFormat(customUserDebugToken)
    val hasRecaptchaKey = !recaptchaSiteKey.isNullOrBlank()
    return if (isDebugBuild) {
        when {
            hasIntentToken -> AppCheckProviderChoice.DEBUG_WITH_INTENT_TOKEN
            hasUserToken -> AppCheckProviderChoice.DEBUG_WITH_USER_TOKEN
            hasCachedIntentDebugToken -> AppCheckProviderChoice.DEBUG_CACHED_INTENT_TOKEN
            hasRecaptchaKey -> AppCheckProviderChoice.RECAPTCHA_ENTERPRISE
            else -> AppCheckProviderChoice.DEBUG_FALLBACK
        }
    } else {
        when {
            hasUserToken -> AppCheckProviderChoice.DEBUG_WITH_USER_TOKEN
            hasRecaptchaKey -> AppCheckProviderChoice.RECAPTCHA_ENTERPRISE
            else -> AppCheckProviderChoice.NONE
        }
    }
}

private val appCheckLock = Any()

@Volatile
private var appCheckInstalled = false

@Volatile
private var forceNextTokenRefresh = false

@Volatile
private var activeProviderTag: String = "NONE"

@Volatile
private var lastAppCheckErrorDetail: String? = null

fun getLastAppCheckDiagnostic(): String? {
    val err = lastAppCheckErrorDetail?.trim().orEmpty()
    if (err.isBlank()) return null
    return "$activeProviderTag: ${err.take(120)}"
}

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
        val customUserToken = bridgePrefs.getString(KEY_CUSTOM_USER_DEBUG_TOKEN, null)?.trim()
        val siteKey = runCatching { appContext.getString(R.string.recaptcha_site_key) }
            .getOrNull()
            ?.trim()
            .orEmpty()

        val choice = resolveAppCheckProviderChoice(
            isDebugBuild = BuildConfig.DEBUG,
            intentDebugToken = debugToken,
            customUserDebugToken = customUserToken,
            hasCachedIntentDebugToken = hasCachedIntentToken,
            recaptchaSiteKey = siteKey
        )

        when (choice) {
            AppCheckProviderChoice.DEBUG_WITH_INTENT_TOKEN -> {
                persistDebugSecretSynchronously(appContext, debugToken!!)
                bridgePrefs.edit()
                    .putBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeProviderTag = "DEBUG_INTENT"
                appCheckInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed with registered intent token.")
            }

            AppCheckProviderChoice.DEBUG_WITH_USER_TOKEN -> {
                if (!appCheckInstalled) {
                    persistDebugSecretSynchronously(appContext, customUserToken!!)
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    activeProviderTag = "DEBUG_USER"
                    appCheckInstalled = true
                    triggerAsyncTokenWarmup()
                    Log.d(TAG, "DebugAppCheckProviderFactory installed with user-activated sideload token.")
                }
            }

            AppCheckProviderChoice.DEBUG_CACHED_INTENT_TOKEN -> {
                if (!appCheckInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    activeProviderTag = "DEBUG_CACHED"
                    appCheckInstalled = true
                    Log.d(TAG, "DebugAppCheckProviderFactory installed with cached registered token.")
                }
            }

            AppCheckProviderChoice.RECAPTCHA_ENTERPRISE -> {
                if (!appCheckInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    activeProviderTag = "RECAPTCHA"
                    appCheckInstalled = true
                    triggerAsyncTokenWarmup()
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for real-device attestation.")
                }
            }

            AppCheckProviderChoice.DEBUG_FALLBACK -> {
                if (!appCheckInstalled) {
                    Log.w(TAG, "No debug token and no recaptcha_site_key; falling back to DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    activeProviderTag = "DEBUG_FALLBACK"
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

private fun persistDebugSecretSynchronously(appContext: Context, secretToken: String) {
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    val debugStorePrefs = appContext.getSharedPreferences(
        "$DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    // Synchronous commit() is mandatory before installing DebugAppCheckProviderFactory.
    debugStorePrefs.edit()
        .putString(DEBUG_SECRET_KEY, secretToken)
        .commit()
}

private fun triggerAsyncTokenWarmup(forceRefresh: Boolean = false) {
    runCatching {
        FirebaseAppCheck.getInstance()
            .getAppCheckToken(forceRefresh)
            .addOnSuccessListener {
                lastAppCheckErrorDetail = null
            }
            .addOnFailureListener { err ->
                lastAppCheckErrorDetail = err.localizedMessage ?: err.javaClass.simpleName
                Log.w(TAG, "Background App Check token warmup failed ($activeProviderTag): ${err.message}")
            }
    }
}

/**
 * Returns the direct Firebase Console App Check Apps URL for the active Firebase project so
 * users sideloading outside Google Play can register their device debug token in one tap.
 */
fun getFirebaseAppCheckAppsConsoleUrl(): String {
    val projectId = runCatching { FirebaseApp.getInstance().options.projectId?.trim().orEmpty() }
        .getOrDefault("")
    return if (projectId.isNotBlank()) {
        "https://console.firebase.google.com/project/$projectId/appcheck/apps"
    } else {
        "https://console.firebase.google.com/"
    }
}

/**
 * Returns a stable UUIDv4 debug token for this device (so sideloaded car head-units and phones
 * can register it in Firebase Console -> App Check -> Manage debug tokens without needing Logcat).
 */
fun getOrCreateLocalDeviceDebugToken(context: Context): String {
    val appContext = context.applicationContext
    val bridgePrefs = appContext.getSharedPreferences(BRIDGE_PREFS_NAME, Context.MODE_PRIVATE)
    val savedUser = bridgePrefs.getString(KEY_CUSTOM_USER_DEBUG_TOKEN, null)?.trim()
    if (isValidAppCheckDebugTokenFormat(savedUser)) {
        return savedUser!!
    }
    val existingLocal = bridgePrefs.getString(KEY_DEVICE_LOCAL_DEBUG_UUID, null)?.trim()
    if (isValidAppCheckDebugTokenFormat(existingLocal)) {
        return existingLocal!!
    }
    val generated = UUID.randomUUID().toString()
    bridgePrefs.edit().putString(KEY_DEVICE_LOCAL_DEBUG_UUID, generated).commit()
    return generated
}

fun hasUserActivatedAppCheckDebugToken(context: Context): Boolean {
    val bridgePrefs = context.applicationContext.getSharedPreferences(BRIDGE_PREFS_NAME, Context.MODE_PRIVATE)
    return isValidAppCheckDebugTokenFormat(bridgePrefs.getString(KEY_CUSTOM_USER_DEBUG_TOKEN, null))
}

/**
 * Persists a Firebase Console registered App Check debug token on sideloaded devices and
 * immediately switches FirebaseAppCheck to DebugAppCheckProviderFactory without restarting the app.
 */
fun activateUserAppCheckDebugToken(context: Context, rawToken: String): Boolean = synchronized(appCheckLock) {
    val trimmed = rawToken.trim()
    if (!isValidAppCheckDebugTokenFormat(trimmed)) return@synchronized false
    return@synchronized runCatching {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val bridgePrefs = appContext.getSharedPreferences(BRIDGE_PREFS_NAME, Context.MODE_PRIVATE)
        bridgePrefs.edit()
            .putString(KEY_CUSTOM_USER_DEBUG_TOKEN, trimmed)
            .putString(KEY_DEVICE_LOCAL_DEBUG_UUID, trimmed)
            .commit()
        persistDebugSecretSynchronously(appContext, trimmed)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        activeProviderTag = "DEBUG_USER"
        lastAppCheckErrorDetail = null
        appCheckInstalled = true
        forceNextTokenRefresh = true
        triggerAsyncTokenWarmup(forceRefresh = true)
        Log.d(TAG, "Activated user-provided App Check debug token immediately.")
        true
    }.getOrElse { e ->
        Log.e(TAG, "Failed to activate user App Check debug token", e)
        false
    }
}

fun resetToAutomaticRecaptchaAppCheck(context: Context) = synchronized(appCheckLock) {
    runCatching {
        val appContext = context.applicationContext
        val bridgePrefs = appContext.getSharedPreferences(BRIDGE_PREFS_NAME, Context.MODE_PRIVATE)
        bridgePrefs.edit().remove(KEY_CUSTOM_USER_DEBUG_TOKEN).commit()
        val siteKey = runCatching { appContext.getString(R.string.recaptcha_site_key) }
            .getOrNull()
            ?.trim()
            .orEmpty()
        if (siteKey.isNotBlank() && FirebaseApp.getApps(appContext).isNotEmpty()) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
            activeProviderTag = "RECAPTCHA"
            lastAppCheckErrorDetail = null
            appCheckInstalled = true
            forceNextTokenRefresh = true
            triggerAsyncTokenWarmup(forceRefresh = true)
        }
    }
}

/**
 * Safely warms or refreshes an App Check token before AI generation retries.
 */
suspend fun warmOrRefreshAppCheckToken(forceRefresh: Boolean = false): Boolean {
    val shouldForce = forceRefresh || forceNextTokenRefresh
    forceNextTokenRefresh = false
    return runCatching {
        withTimeoutOrNull(8_000L) {
            val tokenResult = FirebaseAppCheck.getInstance()
                .getAppCheckToken(shouldForce)
                .await()
            val ok = tokenResult.token.isNotBlank()
            if (ok) lastAppCheckErrorDetail = null
            ok
        } ?: false
    }.onFailure { err ->
        lastAppCheckErrorDetail = err.localizedMessage ?: err.javaClass.simpleName
        Log.w(TAG, "App Check token fetch failed ($activeProviderTag): ${err.message}")
    }.getOrDefault(false)
}
