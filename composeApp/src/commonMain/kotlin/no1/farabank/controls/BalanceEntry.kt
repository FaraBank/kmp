package no1.farabank.controls

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal

@Composable
fun BalanceEntry(
	value: String,
	onValueChange: (String) -> Unit,
	modifier: Modifier = Modifier,
	label: @Composable (() -> Unit)? = null,
	error: String = "",
	symbol: String? = null,
) {
	var field by remember {
		mutableStateOf(TextFieldValue(value, selection = TextRange(value.length)))
	}
	if (value != field.text) {
		field = TextFieldValue(value, selection = TextRange(value.length))
	}

	CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
		TextField(
			value = field,
			onValueChange = { next ->
				val edit = BalanceMask.apply(field.text, next.text, next.selection.end)
				field = TextFieldValue(edit.text, selection = TextRange(edit.cursor))
				if (edit.text != value) {
					onValueChange(edit.text)
				}
			},
			modifier = modifier
				.fillMaxWidth()
				.testTag("balance"),
			leadingIcon = {
				if (symbol.isNullOrBlank()) {
					Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
				} else {
					LeadingGlyph(symbol, "balance-symbol")
				}
			},
			label = label,
			placeholder = { Text("0.00") },
			supportingText = if (error.isEmpty()) null else {
				{ Text(error) }
			},
			isError = error.isNotEmpty(),
			singleLine = true,
			keyboardOptions = KeyboardOptions(
				keyboardType = KeyboardType.Decimal,
				autoCorrectEnabled = false,
			),
			textStyle = TextStyle(textDirection = TextDirection.Ltr),
		)
	}
}

data class BalanceEdit(
	val text: String,
	val cursor: Int,
)

object BalanceMask {
	private const val MAX_INTEGER = 15
	private const val MAX_FRACTION = 2

	fun apply(previous: String?, current: String?, cursor: Int): BalanceEdit {
		val head = head(current)
		if (previous.orEmpty() == head) {
			return BalanceEdit(head, cursor.coerceIn(0, head.length))
		}

		val source = withoutDeletedSeparator(previous.orEmpty(), head, cursor)
		val collected = collect(source.text, source.cursor)
		return BalanceEdit(format(collected.text), mapCursor(collected.text, collected.cursor))
	}

	fun parse(text: String): BigDecimal? {
		val plain = buildString(text.length) {
			for (character in text) {
				if (character in '0'..'9' || character == '.') {
					append(character)
				}
			}
		}.removeSuffix(".")
		if (plain.isEmpty()) {
			return null
		}

		return runCatching { BigDecimal.parseString(plain) }.getOrNull()
	}

	private fun format(plain: String): String {
		if (plain.isEmpty()) {
			return ""
		}

		val dot = plain.indexOf('.')
		val integer = if (dot < 0) plain else plain.substring(0, dot)
		val fraction = if (dot < 0) null else plain.substring(dot + 1)
		val grouped = group(integer.trimStart('0').ifEmpty { "0" })
		return if (fraction == null) grouped else "$grouped.$fraction"
	}

	private fun group(digits: String): String {
		val grouped = StringBuilder(digits.length + digits.length / 3)
		val offset = digits.length % 3
		for (index in digits.indices) {
			if (index > 0 && (index - offset) % 3 == 0) {
				grouped.append(',')
			}
			grouped.append(digits[index])
		}
		return grouped.toString()
	}

	private fun mapCursor(plain: String, plainCursor: Int): Int {
		val kept = plainCursor.coerceIn(0, plain.length)
		val dot = plain.indexOf('.')
		val integer = if (dot < 0) plain else plain.substring(0, dot)
		val removed = leadingZerosRemoved(integer)
		return place(format(plain), (kept - removed).coerceAtLeast(0))
	}

	private fun leadingZerosRemoved(integer: String): Int {
		if (integer.isEmpty()) {
			return 0
		}

		val first = integer.indexOfFirst { it != '0' }
		return if (first < 0) integer.length - 1 else first
	}

	private fun place(formatted: String, kept: Int): Int {
		if (kept <= 0) {
			return 0
		}

		var seen = 0
		for (index in formatted.indices) {
			if (formatted[index] == ',') {
				continue
			}

			seen++
			if (seen != kept) {
				continue
			}

			val next = index + 1
			return if (next < formatted.length && formatted[next] == ',') next + 1 else next
		}
		return formatted.length
	}

	private fun collect(text: String, cursor: Int): Collected {
		val builder = StringBuilder(text.length)
		var dot = false
		var integerDigits = 0
		var fractionDigits = 0
		var mapped = 0
		val limit = cursor.coerceIn(0, text.length)
		for (index in text.indices) {
			val before = builder.length
			val character = text[index]
			val normalized = character.normalizeDigit()
			when {
				normalized in '0'..'9' && !dot && integerDigits < MAX_INTEGER -> {
					builder.append(normalized)
					integerDigits++
				}

				normalized in '0'..'9' && dot && fractionDigits < MAX_FRACTION -> {
					builder.append(normalized)
					fractionDigits++
				}

				character.isDecimalSeparator() && !dot -> {
					if (builder.isEmpty()) {
						builder.append('0')
					}
					builder.append('.')
					dot = true
				}
			}
			if (index < limit && builder.length != before) {
				mapped = builder.length
			}
		}
		return Collected(builder.toString(), mapped)
	}

	private fun withoutDeletedSeparator(previous: String, current: String, cursor: Int): Source {
		val clamped = cursor.coerceIn(0, current.length)
		if (previous.length != current.length + 1) {
			return Source(current, clamped)
		}

		var index = 0
		while (index < current.length && previous[index] == current[index]) {
			index++
		}

		if (index >= previous.length || previous[index] != ',' || previous.substring(index + 1) != current.substring(index)) {
			return Source(current, clamped)
		}

		var cut = index - 1
		while (cut >= 0 && previous[cut] == ',') {
			cut--
		}

		if (cut < 0) {
			return Source(current, clamped)
		}

		return Source(previous.removeRange(cut, cut + 1), minOf(cut, previous.length - 1))
	}

	private fun head(text: String?): String {
		if (text.isNullOrEmpty()) {
			return ""
		}

		return if (text.length <= 256) text else text.substring(0, 256)
	}

	private fun Char.normalizeDigit(): Char {
		val value = digitToIntOrNull() ?: return this
		if (value !in 0..9) {
			return this
		}

		return '0' + value
	}

	private fun Char.isDecimalSeparator(): Boolean {
		return this == '.' || this == '\u066B' || this == '/'
	}

	private data class Collected(val text: String, val cursor: Int)

	private data class Source(val text: String, val cursor: Int)
}
