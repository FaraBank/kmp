package no1.farabank.primitives

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IbanTest {
    private val digits = "820540102680020817909002"

    @Test
    fun parsesGroupedIban() {
        val iban = Iban.tryParse("IR82 0540 1026 8002 0817 9090 02")

        assertNotNull(iban)
        assertEquals("IR", iban.code)
        assertEquals(digits, iban.number)
        assertEquals("IR$digits", iban.value)
    }

    @Test
    fun parsesDashesAndLowercaseCountryCode() {
        val iban = Iban.tryParse("ir82-0540-1026-8002-0817-9090-02")

        assertNotNull(iban)
        assertEquals("ir", iban.code)
        assertEquals(digits, iban.number)
        assertEquals("ir$digits", iban.value)
    }

    @Test
    fun keepsNonAsciiDigits() {
        listOf('\u06F0', '\u0660').forEach { zero ->
            val number = buildString(24) {
                repeat(24) { index ->
                    append(zero + (index % 10))
                }
            }

            val iban = Iban.tryParse("IR$number")

            assertNotNull(iban)
            assertEquals("IR", iban.code)
            assertEquals(number, iban.number)
        }
    }

    @Test
    fun rejectsUnusableValues() {
        listOf(null, "", " ", "I", "IR", "IR123", "IR82O540102680020817909002").forEach { value ->
            assertNull(Iban.tryParse(value), value)
        }
    }

    @Test
    fun rejectsWhenCountryCodeIsNotTheFirstTwoCharacters() {
        assertNull(Iban.tryParse(" IR$digits"))
    }

    @Test
    fun rejectsTooManyDigits() {
        assertNull(Iban.tryParse("IR${digits}1"))
    }
}
