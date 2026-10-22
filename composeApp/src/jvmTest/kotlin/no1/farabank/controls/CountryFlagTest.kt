package no1.farabank.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CountryFlagTest {
    @Test
    fun buildsAFlagFromTheCountryCode() {
        assertEquals("\uD83C\uDDEE\uD83C\uDDF7", countryFlag("ir8205"))
        assertEquals(countryFlag("IR"), countryFlag("IR82-05"))
    }

    @Test
    fun waitsForTwoLetters() {
        assertNull(countryFlag(""))
        assertNull(countryFlag("I"))
        assertNull(countryFlag("8R"))
    }
}
