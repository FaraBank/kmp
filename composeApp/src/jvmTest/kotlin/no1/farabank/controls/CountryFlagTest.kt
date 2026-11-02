package no1.farabank.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CountryFlagTest {
    @Test
    fun `when a country code is given, then a flag is built`() {
        // Arrange
        val fromDigits = "ir8205"
        val letters = "IR"
        val grouped = "IR82-05"

        // Act
        val flag = countryFlag(fromDigits)
        val fromLetters = countryFlag(letters)
        val fromGrouped = countryFlag(grouped)

        // Assert
        assertEquals("\uD83C\uDDEE\uD83C\uDDF7", flag)
        assertEquals(fromLetters, fromGrouped)
    }

    @Test
    fun `when fewer than two letters are given, then no flag is built`() {
        // Arrange
        val codes = listOf("", "I", "8R")

        codes.forEach { code ->
            // Act
            val flag = countryFlag(code)

            // Assert
            assertNull(flag)
        }
    }
}
