package com.example.firebase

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
private const val HARNESS_PREFS = "samajh_appcheck_harness_prefs"
private const val KEY_HAS_HARNESS_DEBUG_TOKEN = "has_harness_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val siteKey = resolveRecaptchaSiteKey(context)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val harnessPrefs = context.getSharedPreferences(HARNESS_PREFS, Context.MODE_PRIVATE)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory initializes.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                harnessPrefs.edit()
                    .putBoolean(KEY_HAS_HARNESS_DEBUG_TOKEN, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
                installDebugProvider()
            } else if (harnessPrefs.getBoolean(KEY_HAS_HARNESS_DEBUG_TOKEN, false)) {
                Log.d(TAG, "Using previously configured harness debug token.")
                installDebugProvider()
            } else if (!siteKey.isNullOrBlank()) {
                // On physical devices running a debug APK without a pre-registered Intent token,
                // use reCAPTCHA Enterprise so Firebase App Check attestation succeeds cleanly.
                Log.i(TAG, "No harness debug token found; installing RecaptchaAppCheckProviderFactory.")
                installRecaptchaProvider(siteKey)
            } else {
                Log.w(TAG, "No debug token or recaptcha_site_key found; falling back to DebugAppCheckProviderFactory.")
                installDebugProvider()
            }
        } else {
            if (!siteKey.isNullOrBlank()) {
                installRecaptchaProvider(siteKey)
            } else {
                Log.e(TAG, "recaptcha_site_key string resource is missing or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return context.getString(resId).takeIf { it.isNotBlank() }
}

private fun installDebugProvider() {
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        DebugAppCheckProviderFactory.getInstance()
    )
    Log.d(TAG, "DebugAppCheckProviderFactory installed.")
}

private fun installRecaptchaProvider(siteKey: String) {
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
}
