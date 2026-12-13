package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.AppStrings
import com.example.model.AiFeatureKey
import com.example.model.AiLanguage
import com.example.model.NexoraEconomy
import com.example.model.PaymentMethod
import com.example.model.PlanTier
import com.example.model.TaskPriority
import com.example.model.UiLanguage
import com.example.ui.screens.computeGstBreakdown
import com.example.utils.AiTextFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nexora AI", appName)
    }

    @Test
    fun `urdu language uses rtl and localized strings`() {
        assertTrue(UiLanguage.URDU.isRtl)
        assertFalse(UiLanguage.ENGLISH.isRtl)
        assertFalse(UiLanguage.ROMAN_URDU.isRtl)

        val enStrings = AppStrings.forLanguage(UiLanguage.ENGLISH)
        assertEquals("Nexora AI", enStrings.appName)

        val urStrings = AppStrings.forLanguage(UiLanguage.URDU)
        assertEquals("نیکزورا AI", urStrings.appName)

        val romanStrings = AppStrings.forLanguage(UiLanguage.ROMAN_URDU)
        assertEquals("Next-Gen Intelligence. Har Kaam Ab Asaan.", romanStrings.tagline)
    }

    @Test
    fun `enum parsing safely falls back on unknown values`() {
        assertEquals(PlanTier.FREE, PlanTier.fromRaw("UNKNOWN_TIER"))
        assertEquals(AiLanguage.AUTO, AiLanguage.fromRaw(null))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromRaw("INVALID"))
        assertEquals(PaymentMethod.JAZZCASH, PaymentMethod.fromRaw("UNKNOWN"))
        assertTrue(AiFeatureKey.entries.contains(AiFeatureKey.FUTURISTIC))
    }

    @Test
    fun `ai text formatter strips markdown artifacts cleanly`() {
        val raw = "### **Hello Nexora** ^1\n* First item — **bold** and `code`\n- Second item ^2"
        val cleaned = AiTextFormatter.cleanResponse(raw)
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("^"))
        assertFalse(cleaned.contains("`"))
        assertTrue(cleaned.contains("Hello Nexora"))
        assertTrue(cleaned.contains("First item"))
    }

    @Test
    fun `diamond economy and 72 hour bonus interval match spec`() {
        assertEquals(259_200_000L, NexoraEconomy.BONUS_72H_INTERVAL_MS)
        assertEquals(2L, AiFeatureKey.CHAT.diamondCost)
        assertEquals(2L, AiFeatureKey.TRANSLATOR.diamondCost)
        assertEquals(3L, AiFeatureKey.VOICE.diamondCost)
        assertEquals(4L, AiFeatureKey.WRITING.diamondCost)
        assertEquals(5L, AiFeatureKey.QUIZ.diamondCost)
        assertEquals(5L, AiFeatureKey.CODE.diamondCost)
        assertEquals(6L, AiFeatureKey.IMAGE.diamondCost)
        assertEquals(7L, AiFeatureKey.DOCUMENT.diamondCost)
        assertEquals(8L, AiFeatureKey.PDF.diamondCost)
        assertEquals(60L, NexoraEconomy.DEFAULT_FREE_DIAMONDS)
        assertEquals(60L, PlanTier.FREE.defaultDiamonds)
        assertEquals(10L, AiFeatureKey.FUTURISTIC.diamondCost)
        assertTrue(PlanTier.FREE.defaultDiamonds < PlanTier.PRO.defaultDiamonds)
        assertTrue(PlanTier.PRO.defaultDiamonds < PlanTier.PREMIUM.defaultDiamonds)
    }

    @Test
    fun `gst calculator exclusive and inclusive math works accurately`() {
        val exclusive = computeGstBreakdown(
            unitAmount = 1000.0,
            quantity = 2,
            discountPercent = 10.0,
            gstRate = 18.0,
            isExclusive = true,
            currency = "PKR"
        )
        assertEquals(2000.0, exclusive.grossSubtotal, 0.01)
        assertEquals(200.0, exclusive.discountAmount, 0.01)
        assertEquals(1800.0, exclusive.netAmount, 0.01)
        assertEquals(324.0, exclusive.gstAmount, 0.01)
        assertEquals(162.0, exclusive.halfTaxSplit, 0.01)
        assertEquals(2124.0, exclusive.totalAmount, 0.01)

        val inclusive = computeGstBreakdown(
            unitAmount = 1180.0,
            quantity = 1,
            discountPercent = 0.0,
            gstRate = 18.0,
            isExclusive = false,
            currency = "PKR"
        )
        assertEquals(1000.0, inclusive.netAmount, 0.01)
        assertEquals(180.0, inclusive.gstAmount, 0.01)
        assertEquals(90.0, inclusive.halfTaxSplit, 0.01)
        assertEquals(1180.0, inclusive.totalAmount, 0.01)
    }

    @Test
    fun `app check config resource exists and debug secret persists synchronously`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        assertTrue(resId != 0)
        assertTrue(context.getString(resId).isNotBlank())

        val launchIntent = android.content.Intent().putExtra(
            "FIREBASE_APPCHECK_DEBUG_TOKEN",
            "00000000-0000-4000-8000-000000000001"
        )
        com.example.firebase.configureAppCheck(context, launchIntent)
        val persistenceKey = com.google.firebase.FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        assertEquals(
            "00000000-0000-4000-8000-000000000001",
            prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
        )
    }

    @Test
    fun `app check diagnostic formatting preserves underlying attestation root error`() {
        assertTrue(com.example.firebase.isRetryBackoffErrorMessage("Too many attempts."))
        assertTrue(
            com.example.firebase.isHttpExchangeRejectionMessage(
                "Error returned from API. code: 403 body: App attestation failed."
            )
        )

        val formattedWithRoot = com.example.firebase.formatAppCheckDiagnosticMessage(
            primaryError = IllegalStateException("Too many attempts."),
            rememberedRootError = "Error returned from API. code: 403 body: App attestation failed."
        )
        assertTrue(formattedWithRoot.contains("Cooldown active after: Error returned from API"))
        assertTrue(formattedWithRoot.contains("403"))

        val formattedWithoutRoot = com.example.firebase.formatAppCheckDiagnosticMessage(
            primaryError = IllegalStateException("Too many attempts."),
            rememberedRootError = null
        )
        assertTrue(formattedWithoutRoot.contains("cooldown active"))
    }
}
