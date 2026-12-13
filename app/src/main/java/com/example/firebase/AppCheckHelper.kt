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
private const val TOKEN_FETCH_TIMEOUT_MS = 25_000L

@Volatile
private var lastAttestationRootError: String? = null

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
                DebugAppCheckProviderFactory.getInstance()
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
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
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

internal fun isRetryBackoffErrorMessage(message: String?): Boolean =
    message.orEmpty().contains("too many attempts", ignoreCase = true)

internal fun isHttpExchangeRejectionMessage(message: String?): Boolean =
    message.orEmpty().contains("error returned from api", ignoreCase = true)

internal fun formatAppCheckDiagnosticMessage(
    primaryError: Throwable,
    rememberedRootError: String?
): String {
    val raw = primaryError.message.orEmpty().trim()
    val detail = when {
        isRetryBackoffErrorMessage(raw) && !rememberedRootError.isNullOrBlank() ->
            " (Cooldown active after: $rememberedRootError)"
        isRetryBackoffErrorMessage(raw) ->
            " (Temporary App Check cooldown active — wait a few seconds or restart the app and retry.)"
        raw.isNotBlank() ->
            " ($raw)"
        else -> ""
    }
    return "App Check verification could not complete$detail. Please check your internet connection, ensure Google Play Services is updated, and tap Report if this continues."
}

suspend fun ensureValidAppCheckToken(forceRefresh: Boolean = false): Result<String> {
    return try {
        val token = fetchTokenValue(forceRefresh)
        lastAttestationRootError = null
        Result.success(token)
    } catch (firstErr: Exception) {
        val firstMessage = firstErr.message.orEmpty().trim()
        if (firstMessage.isNotBlank() && !isRetryBackoffErrorMessage(firstMessage)) {
            lastAttestationRootError = firstMessage
        }

        // NetworkClient enforces RetryManager backoff immediately after HTTP failures (400/403/404).
        // Calling getAppCheckToken(true) right away would fail with "Too many attempts." and mask firstErr.
        val shouldRetryLocalOnce = !forceRefresh &&
            !isRetryBackoffErrorMessage(firstMessage) &&
            !isHttpExchangeRejectionMessage(firstMessage) &&
            (firstErr is kotlinx.coroutines.TimeoutCancellationException ||
                firstMessage.contains("placeholder token", ignoreCase = true))

        if (shouldRetryLocalOnce) {
            Log.w(TAG, "App Check token attempt timed out or returned placeholder; retrying once after brief pause", firstErr)
            kotlinx.coroutines.delay(1_200L)
            try {
                val refreshed = fetchTokenValue(forceRefresh = true)
                lastAttestationRootError = null
                return Result.success(refreshed)
            } catch (retryErr: Exception) {
                val chosenError = if (isRetryBackoffErrorMessage(retryErr.message)) firstErr else retryErr
                Log.e(TAG, "App Check retry failed", chosenError)
                return Result.failure(
                    AppCheckAttestationException(
                        formatAppCheckDiagnosticMessage(chosenError, lastAttestationRootError),
                        chosenError
                    )
                )
            }
        }

        Log.e(TAG, "App Check token fetch failed", firstErr)
        Result.failure(
            AppCheckAttestationException(
                formatAppCheckDiagnosticMessage(firstErr, lastAttestationRootError),
                firstErr
            )
        )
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
