package com.quicklink.hyundai

import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.WidgetSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetClimateModelTest {

    @Test
    fun hotAndColdWidgetsKeepIndependentTempAndTiming() {
        val defaultClimate = ClimateOptions(temperatureF = 72, durationMinutes = 10)
        val coldSlot = WidgetSlot(
            actionType = QuickActionType.START_COLD,
            customLabel = "Cold Start",
            customClimate = DefaultPresets.coldClimate(tempF = 63, durationMinutes = 5)
        )
        val hotSlot = WidgetSlot(
            actionType = QuickActionType.START_HOT,
            customLabel = "Hot Start",
            customClimate = DefaultPresets.hotClimate(tempF = 80, durationMinutes = 8)
        )

        val coldResolved = coldSlot.resolveClimate(defaultClimate, emptyList())
        val hotResolved = hotSlot.resolveClimate(defaultClimate, emptyList())

        assertEquals(63, coldResolved.temperatureF)
        assertEquals(5, coldResolved.durationMinutes)
        assertFalse(coldResolved.defrost)

        assertEquals(80, hotResolved.temperatureF)
        assertEquals(8, hotResolved.durationMinutes)
        assertTrue(hotResolved.defrost)
        assertEquals(1, hotResolved.heating1Code())
    }
}
