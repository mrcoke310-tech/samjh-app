package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.AppStrings
import com.example.model.AiLanguage
import com.example.model.PlanTier
import com.example.model.TaskPriority
import com.example.model.UiLanguage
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
        assertEquals("SamajhAI", appName)
    }

    @Test
    fun `urdu language uses rtl and localized strings`() {
        assertTrue(UiLanguage.URDU.isRtl)
        assertFalse(UiLanguage.ENGLISH.isRtl)
        assertFalse(UiLanguage.ROMAN_URDU.isRtl)

        val urStrings = AppStrings.forLanguage(UiLanguage.URDU)
        assertEquals("سمجھ AI", urStrings.appName)

        val romanStrings = AppStrings.forLanguage(UiLanguage.ROMAN_URDU)
        assertEquals("Har Mushkil Baat, Ab Asaan.", romanStrings.tagline)
    }

    @Test
    fun `enum parsing safely falls back on unknown values`() {
        assertEquals(PlanTier.FREE, PlanTier.fromRaw("UNKNOWN_TIER"))
        assertEquals(AiLanguage.AUTO, AiLanguage.fromRaw(null))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromRaw("INVALID"))
    }
}
