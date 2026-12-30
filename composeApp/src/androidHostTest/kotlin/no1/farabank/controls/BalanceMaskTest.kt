package no1.farabank.controls

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BalanceMaskTest {
    @Suppress("KotlinMisorderedAssertEqualsArguments")
	@Test
    fun `when a balance is typed, then digits are grouped`() {
        // Arrange
        // Act
        // Assert
        assertEquals(BalanceEdit("1", 1), BalanceMask.apply("", "1", 1))
        assertEquals(BalanceEdit("12", 2), BalanceMask.apply("1", "12", 2))
        assertEquals(BalanceEdit("123", 3), BalanceMask.apply("12", "123", 3))
        assertEquals(BalanceEdit("1,234", 5), BalanceMask.apply("123", "1234", 4))
        assertEquals(BalanceEdit("12,345,678", 10), BalanceMask.apply("", "12345678", 8))
    }

	@Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `when a decimal is typed, then extra fraction digits are dropped`() {
        // Arrange
        // Act
        // Assert
        assertEquals(BalanceEdit("1,234.", 6), BalanceMask.apply("1,234", "1,234.", 6))
        assertEquals(BalanceEdit("1,234.5", 7), BalanceMask.apply("1,234.", "1,234.5", 7))
        assertEquals(BalanceEdit("1,234.56", 8), BalanceMask.apply("1,234.5", "1,234.56", 8))
        assertEquals(BalanceEdit("1,234.56", 8), BalanceMask.apply("1,234.56", "1,234.569", 9))
        assertEquals(BalanceEdit("0.5", 3), BalanceMask.apply("", ".5", 2))
        assertEquals(BalanceEdit("12.5", 4), BalanceMask.apply("", "12/5", 4))
    }

    @Test
    fun `when non-English digits are typed, then they are converted`() {
        listOf('\u06F0', '\u0660', '\u0966', '\uFF10').forEach { zero ->
            // Arrange
            val typed = local("1234.5", zero)

            // Act
            val edit = BalanceMask.apply("", typed, 6)

            // Assert
            assertEquals("1,234.5", edit.text)
        }
        // Arrange
        val persian = "۱٬۲۳۴٫۵۶"

        // Act
        val persianEdit = BalanceMask.apply("", persian, 8)

        // Assert
        assertEquals("1,234.56", persianEdit.text)
    }

    @Test
    fun `when a balance has leading zeros, then they are dropped`() {
        // Arrange
        // Act
        // Assert
        assertEquals("12", BalanceMask.apply("", "00012", 5).text)
        assertEquals("0.50", BalanceMask.apply("", "0.50", 4).text)
        assertEquals("0.5", BalanceMask.apply("", "00.5", 4).text)
    }

    @Test
    fun `when backspace is pressed on a comma, then the preceding digit is deleted`() {
        // Arrange
        val previous = "1,234"
        val typed = "1234"

        // Act
        val edit = BalanceMask.apply(previous, typed, 1)

        // Assert
        assertEquals("234", edit.text)
        assertEquals(0, edit.cursor)
    }

    @Test
    fun `when a digit is inserted in the middle, then the caret stays there`() {
        // Arrange
        val previous = "1,234"
        val typed = "19,234"

        // Act
        val edit = BalanceMask.apply(previous, typed, 2)

        // Assert
        assertEquals("19,234", edit.text)
        assertEquals(3, edit.cursor)
    }

    @Test
    fun `when the caret moves, then the text stays the same`() {
        // Arrange
        val text = "1,234.50"

        // Act
        val atTwo = BalanceMask.apply(text, text, 2)
        val atFive = BalanceMask.apply(text, text, 5)

        // Assert
        assertEquals(BalanceEdit(text, 2), atTwo)
        assertEquals(BalanceEdit(text, 5), atFive)
    }

    @Test
    fun `when a grouped amount is parsed, then the numeric value is read`() {
        // Arrange
        // Act
        // Assert
        assertEquals(BigDecimal.parseString("1234.5"), BalanceMask.parse("1,234.5"))
        assertEquals(BigDecimal.parseString("0"), BalanceMask.parse("0."))
        assertNull(BalanceMask.parse(""))
    }

    private fun local(english: String, zero: Char): String {
        return buildString(english.length) {
            for (character in english) {
                append(if (character in '0'..'9') zero + (character - '0') else character)
            }
        }
    }
}
