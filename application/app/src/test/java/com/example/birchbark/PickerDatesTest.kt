package com.example.birchbark

import com.example.birchbark.ui.theme.PickerDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// See #113 in LLM.md
/**
 * Unit tests for converting between a date field's text and the date picker's
 * value, so picking a day always fills in that same day.
 */
class PickerDatesTest {

    @Test
    fun pickedDay_comesBackAsTheSameText() {
        val millis = PickerDates.toPickerMillis("2026-11-20")!!
        assertEquals("2026-11-20", PickerDates.fromPickerMillis(millis))
    }

    @Test
    fun pickerValue_isUtcMidnight() {
        //Nov 20, 2026 00:00 UTC
        assertEquals(1_795_132_800_000L, PickerDates.toPickerMillis("2026-11-20"))
    }

    @Test
    fun spacesAroundTheDate_areIgnored() {
        assertEquals(PickerDates.toPickerMillis("2026-11-20"), PickerDates.toPickerMillis(" 2026-11-20 "))
    }

    @Test
    fun emptyOrBadText_hasNoPickerValue() {
        assertNull(PickerDates.toPickerMillis(""))
        assertNull(PickerDates.toPickerMillis("Nov 20"))
    }
}
