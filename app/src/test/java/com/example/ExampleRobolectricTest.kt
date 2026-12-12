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
        assertEquals(10L, AiFeatureKey.FUTURISTIC.diamondCost)
        assertTrue(PlanTier.FREE.defaultDiamonds < PlanTier.PRO.defaultDiamonds)
        assertTrue(PlanTier.PRO.defaultDiamonds < PlanTier.PREMIUM.defaultDiamonds)
    }
}
