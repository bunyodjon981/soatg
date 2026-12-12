package com.example

import com.example.data.WeatherCategory
import com.example.data.WeatherCodeMapper
import com.example.ui.ClockViewModel
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `buildSnapshot formats 24h and 12h time and Uzbek date correctly`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 12)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 9)
            set(Calendar.MILLISECOND, 250)
        }

        val snap24 = ClockViewModel.buildSnapshot(is24Hour = true, calendar = cal)
        assertEquals("20", snap24.hourDisplay)
        assertEquals("05", snap24.minuteDisplay)
        assertEquals("09", snap24.secondDisplay)
        assertEquals("Шанба, 12 Декабрь 2026", snap24.dateDisplay)

        val snap12 = ClockViewModel.buildSnapshot(is24Hour = false, calendar = cal)
        assertEquals("08", snap12.hourDisplay)
        assertEquals("PM", snap12.amPmLabel)
    }

    @Test
    fun `WeatherCodeMapper maps WMO codes to Uzbek conditions accurately`() {
        assertEquals("Очиқ осмон" to WeatherCategory.CLEAR, WeatherCodeMapper.describe(0))
        assertEquals("Қисман булутли" to WeatherCategory.PARTLY_CLOUDY, WeatherCodeMapper.describe(2))
        assertEquals("Ёмғир" to WeatherCategory.RAIN, WeatherCodeMapper.describe(63))
        assertEquals("Қор" to WeatherCategory.SNOW, WeatherCodeMapper.describe(73))
        assertEquals("Момақалдироқ" to WeatherCategory.STORM, WeatherCodeMapper.describe(95))
    }
}
