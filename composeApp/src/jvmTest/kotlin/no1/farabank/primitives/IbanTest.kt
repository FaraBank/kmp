package no1.farabank.primitives

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IbanTest {
    private val digits = "820540102680020817909002"

    @Test
    fun `when a grouped IBAN is parsed, then it is accepted`() {
        // Arrange
        val text = "IR82 0540 1026 8002 0817 9090 02"

        // Act
        val iban = Iban.tryParse(text)

        // Assert
        assertNotNull(iban)
        assertEquals("IR", iban.code)
        assertEquals(digits, iban.number)
        assertEquals("IR$digits", iban.value)
    }

    @Test
    fun `when an IBAN has dashes and a lowercase country code, then it is parsed`() {
        // Arrange
        val text = "ir82-0540-1026-8002-0817-9090-02"

        // Act
        val iban = Iban.tryParse(text)

        // Assert
        assertNotNull(iban)
        assertEquals("ir", iban.code)
        assertEquals(digits, iban.number)
        assertEquals("ir$digits", iban.value)
    }

    @Test
    fun `when an IBAN contains non-ASCII digits, then they are kept`() {
        listOf('\u06F0', '\u0660').forEach { zero ->
            // Arrange
            val number = buildString(24) {
                repeat(24) { index ->
                    append(zero + (index % 10))
                }
            }

            // Act
            val iban = Iban.tryParse("IR$number")

            // Assert
            assertNotNull(iban)
            assertEquals("IR", iban.code)
            assertEquals(number, iban.number)
        }
    }

    @Test
    fun `when an IBAN value is unusable, then it is rejected`() {
        // Arrange
        val values = listOf(null, "", " ", "I", "IR", "IR123", "IR82O540102680020817909002")

        values.forEach { value ->
            // Act
            val iban = Iban.tryParse(value)

            // Assert
            assertNull(iban, value)
        }
    }

    @Test
    fun `when the country code is not the first two characters, then the IBAN is rejected`() {
        // Arrange
        val value = " IR$digits"

        // Act
        val iban = Iban.tryParse(value)

        // Assert
        assertNull(iban)
    }

    @Test
    fun `when an IBAN has too many digits, then it is rejected`() {
        // Arrange
        val value = "IR${digits}1"

        // Act
        val iban = Iban.tryParse(value)

        // Assert
        assertNull(iban)
    }
}
