package com.quicklink.hyundai

import com.quicklink.hyundai.model.BoxActionType
import com.quicklink.hyundai.model.BoxSize
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.QuickActionType
import com.quicklink.hyundai.model.TempScale
import com.quicklink.hyundai.model.WidgetSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetClimateModelTest {

    @Test
    fun defaultDashboardIncludesBigHotAndColdBoxesWithUnlockAndLoHiRange() {
        val boxes = DefaultPresets.initialDashboardBoxes()
        val hotBox = boxes.first { it.actionType == BoxActionType.START_HOT }
        val coldBox = boxes.first { it.actionType == BoxActionType.START_COLD }

        assertEquals(BoxSize.BIG, hotBox.size)
        assertEquals(BoxActionType.UNLOCK, hotBox.secondaryAction)
        assertEquals(TempScale.HI, hotBox.resolvedClimate().temperatureF)
        assertEquals("HI", hotBox.resolvedClimate().formattedTemp())

        assertEquals(BoxSize.BIG, coldBox.size)
        assertEquals(BoxActionType.UNLOCK, coldBox.secondaryAction)
        assertEquals(TempScale.LO, coldBox.resolvedClimate().temperatureF)
        assertEquals("LO", coldBox.resolvedClimate().formattedTemp())
    }

    @Test
    fun hotAndColdSlotsKeepIndependentTempAndTimingIncludingLoAndHi() {
        val defaultClimate = ClimateOptions(temperatureF = 72, durationMinutes = 10)
        val coldSlot = WidgetSlot(
            actionType = QuickActionType.START_COLD,
            customLabel = "Cold Start",
            customClimate = DefaultPresets.coldClimate(tempF = TempScale.LO, durationMinutes = 5)
        )
        val hotSlot = WidgetSlot(
            actionType = QuickActionType.START_HOT,
            customLabel = "Hot Start",
            customClimate = DefaultPresets.hotClimate(tempF = TempScale.HI, durationMinutes = 8)
        )

        val coldResolved = coldSlot.resolveClimate(defaultClimate, emptyList())
        val hotResolved = hotSlot.resolveClimate(defaultClimate, emptyList())

        assertEquals(TempScale.LO, coldResolved.temperatureF)
        assertEquals("LO", coldResolved.formattedTemp())
        assertEquals(5, coldResolved.durationMinutes)
        assertFalse(coldResolved.defrost)

        assertEquals(TempScale.HI, hotResolved.temperatureF)
        assertEquals("HI", hotResolved.formattedTemp())
        assertEquals(8, hotResolved.durationMinutes)
        assertTrue(hotResolved.defrost)
        assertEquals(1, hotResolved.heating1Code())
    }
}
