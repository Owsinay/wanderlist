package com.wanderlist.ui.components

import com.wanderlist.domain.model.DistanceUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class AppLocaleTest {

    private val date = LocalDate.of(2025, 10, 19)

    @Test
    fun datesArePolishEvenWhenSystemLanguageIsEnglish() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            assertEquals("19 października 2025", date.formatLong())
            assertEquals("19 paź 2025", date.formatMedium())
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun distanceUsesPolishDecimalSeparatorByDefault() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            assertEquals("1,2 km", formatDistance(1_200.0, DistanceUnit.KILOMETERS))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
