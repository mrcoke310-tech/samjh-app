package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val DUMMY_ERROR_TOKEN = "eyJlcnJvciI6IlVOS05PV05fRVJST1IifQ=="
private const val TOKEN_FETCH_TIMEOUT_MS = 12_000L

class AppCheckAttestationException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads the secret.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
                true
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                        true
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun prewarmAppCheck() {
    if (BuildConfig.DEBUG) return
    try {
        FirebaseAppCheck.getInstance()
            .getAppCheckToken(false)
            .addOnFailureListener { err ->
                Log.w(TAG, "App Check release warm-up deferred: ${err.message}", err)
            }
    } catch (e: Exception) {
        Log.w(TAG, "App Check warm-up skipped: ${e.message}", e)
    }
}

suspend fun ensureValidAppCheckToken(forceRefresh: Boolean = false): Result<String> {
    return try {
        val token = fetchTokenValue(forceRefresh)
        Result.success(token)
    } catch (firstErr: Exception) {
        if (!forceRefresh) {
            Log.w(TAG, "Initial App Check fetch failed; retrying with forceRefresh=true", firstErr)
            try {
                val refreshed = fetchTokenValue(forceRefresh = true)
                return Result.success(refreshed)
            } catch (retryErr: Exception) {
                Log.e(TAG, "Forced App Check refresh failed", retryErr)
                return Result.failure(
                    AppCheckAttestationException(buildDiagnosticMessage(retryErr), retryErr)
                )
            }
        }
        Log.e(TAG, "App Check token refresh failed", firstErr)
        Result.failure(AppCheckAttestationException(buildDiagnosticMessage(firstErr), firstErr))
    }
}

private suspend fun fetchTokenValue(forceRefresh: Boolean): String {
    val result = withTimeout(TOKEN_FETCH_TIMEOUT_MS) {
        FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).await()
    }
    val token = result.token
    if (token.isBlank() || token == DUMMY_ERROR_TOKEN) {
        throw AppCheckAttestationException("Firebase App Check returned an invalid placeholder token.")
    }
    return token
}

private fun buildDiagnosticMessage(error: Throwable): String {
    val raw = error.message.orEmpty().trim()
    val detail = if (raw.isNotBlank()) " ($raw)" else ""
    return "App Check verification could not complete$detail. Please check your internet connection, ensure Google Play Services is updated, and verify you are on the latest Nexora AI APK build."
}
