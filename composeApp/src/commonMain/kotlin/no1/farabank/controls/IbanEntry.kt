package no1.farabank.controls

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.iban_needed
import no1.farabank.primitives.Iban
import org.jetbrains.compose.resources.stringResource

@Composable
fun IbanEntry(
	value: String,
	onValueChange: (String) -> Unit,
	modifier: Modifier = Modifier,
	label: @Composable (() -> Unit)? = null,
	error: String = "",
) {
	val interactionSource = remember { MutableInteractionSource() }
	var focused by remember { mutableStateOf(false) }
	var touched by remember { mutableStateOf(false) }
	var localError by remember { mutableStateOf(IbanIssue.None) }
	val needed = stringResource(Res.string.iban_needed)
	val message = error.ifBlank {
		when (localError) {
			IbanIssue.None -> ""
			IbanIssue.Needed -> needed
			IbanIssue.Invalid -> IbanMask.PATTERN
		}
	}
	val colors = TextFieldDefaults.colors()
	val placeholderColor = when {
		message.isNotEmpty() -> colors.errorPlaceholderColor
		focused -> colors.focusedPlaceholderColor
		else -> colors.unfocusedPlaceholderColor
	}
	val tailColor = placeholderColor.copy(alpha = placeholderColor.alpha * 0.6f)
	var field by remember {
		mutableStateOf(TextFieldValue(value, selection = TextRange(value.length)))
	}
	if (value != field.text) {
		field = TextFieldValue(value, selection = TextRange(value.length))
	}

	val remainder = remember(field.text) {
		IbanMask.apply(field.text, field.text, field.text.length).remainder
	}

	CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
		TextField(
			value = field,
			onValueChange = { next ->
				val edit = IbanMask.apply(field.text, next.text, next.selection.end)
				field = TextFieldValue(edit.text, selection = TextRange(edit.cursor))
				if (edit.text != value) {
					onValueChange(edit.text)
				}
			},
			modifier = modifier
				.fillMaxWidth()
				.testTag("iban")
				.onFocusChanged {
					focused = it.isFocused
					if (it.isFocused) {
						touched = true
					} else if (touched) {
						localError = ibanIssue(field.text)
					}
				},
			leadingIcon = {
				val flag = countryFlag(field.text)
				if (flag == null) {
					Icon(Icons.Filled.Tag, contentDescription = null)
				} else {
					LeadingGlyph(flag, "iban-flag")
				}
			},
			label = label,
			placeholder = { Text(IbanMask.PATTERN, maxLines = 1, softWrap = false) },
			supportingText = if (message.isEmpty()) null else {
				{ Text(message) }
			},
			isError = message.isNotEmpty(),
			singleLine = true,
			keyboardOptions = KeyboardOptions(
				capitalization = KeyboardCapitalization.Characters,
				autoCorrectEnabled = false,
			),
			visualTransformation = remember(remainder, tailColor) { IbanTail(remainder, tailColor) },
			interactionSource = interactionSource,
			textStyle = TextStyle(textDirection = TextDirection.Ltr),
		)
	}
}

private enum class IbanIssue {
	None,
	Needed,
	Invalid,
}

private fun ibanIssue(value: String): IbanIssue {
	return when {
		value.isBlank() -> IbanIssue.Needed
		Iban.tryParse(value) == null -> IbanIssue.Invalid
		else -> IbanIssue.None
	}
}

private class IbanTail(
	private val remainder: String,
	private val color: Color,
) : VisualTransformation {
	override fun filter(text: AnnotatedString): TransformedText {
		if (text.isEmpty() || remainder.isEmpty()) {
			return TransformedText(text, OffsetMapping.Identity)
		}

		val shown = buildAnnotatedString {
			append(text)
			withStyle(SpanStyle(color = color)) {
				append(remainder)
			}
		}
		val length = text.length
		val mapping = object : OffsetMapping {
			override fun originalToTransformed(offset: Int): Int = offset.coerceIn(0, length)

			override fun transformedToOriginal(offset: Int): Int = offset.coerceIn(0, length)
		}
		return TransformedText(shown, mapping)
	}
}

data class IbanEdit(
	val text: String,
	val cursor: Int,
	val remainder: String,
)

object IbanMask {
	const val PATTERN = "XX0000-0000-0000-0000-0000-0000"

	private const val BODY_LENGTH = 26

	fun apply(previous: String?, current: String?, cursor: Int): IbanEdit {
		val head = head(current)
		val inserted = inserted(previous, head)
		if (inserted.length > 1) {
			val formatted = tryFind(inserted) ?: tryFind(head)
			if (formatted != null) {
				return finish(formatted, formatted.length)
			}
		}

		val source = withoutDeletedHyphen(previous, head, cursor)
		val plain = collect(source.text, slots = true, BODY_LENGTH)
		val formatted = group(plain)
		val caret = when {
			previous == head && cursor in head.indices && head[cursor] == '-' -> cursor
			source.cursor >= source.text.length -> formatted.length
			else -> place(formatted, collect(source.text.take(source.cursor), slots = true, BODY_LENGTH).length)
		}
		return finish(formatted, caret)
	}

	private fun finish(formatted: String, cursor: Int): IbanEdit {
		return IbanEdit(formatted, cursor.coerceIn(0, formatted.length), suffix(formatted))
	}

	private fun suffix(formatted: String): String {
		if (formatted.isEmpty() || formatted.length >= PATTERN.length) {
			return ""
		}

		return PATTERN.substring(formatted.length)
	}

	private fun tryFind(text: String?): String? {
		val compact = collect(text, slots = false, Int.MAX_VALUE)
		val last = compact.length - BODY_LENGTH
		for (start in 0..last) {
			if (!compact[start].isAsciiLetter() || !compact[start + 1].isAsciiLetter()) {
				continue
			}

			val window = compact.substring(start, start + BODY_LENGTH)
			if (!digitsOnly(window) || Iban.tryParse(window) == null) {
				continue
			}

			return group(window)
		}

		return null
	}

	private fun digitsOnly(window: String): Boolean {
		for (index in 2 until window.length) {
			if (!window[index].isAsciiDigit()) {
				return false
			}
		}

		return true
	}

	private fun withoutDeletedHyphen(previous: String?, current: String, cursor: Int): Source {
		val old = previous.orEmpty()
		val clamped = cursor.coerceIn(0, current.length)
		if (old.length != current.length + 1) {
			return Source(current, clamped)
		}

		var index = 0
		while (index < current.length && old[index] == current[index]) {
			index++
		}

		if (index >= old.length || old[index] != '-' || old.substring(index + 1) != current.substring(index)) {
			return Source(current, clamped)
		}

		var cut = index - 1
		while (cut >= 0 && old[cut] == '-') {
			cut--
		}

		if (cut < 0) {
			return Source(current, clamped)
		}

		return Source(old.removeRange(cut, cut + 1), minOf(cut, old.length - 1))
	}

	private fun inserted(previous: String?, current: String): String {
		val old = previous.orEmpty()
		var prefix = 0
		val prefixLimit = minOf(old.length, current.length)
		while (prefix < prefixLimit && old[prefix] == current[prefix]) {
			prefix++
		}

		var oldEnd = old.length
		var newEnd = current.length
		while (oldEnd > prefix && newEnd > prefix && old[oldEnd - 1] == current[newEnd - 1]) {
			oldEnd--
			newEnd--
		}

		return current.substring(prefix, newEnd)
	}

	private fun collect(text: String?, slots: Boolean, limit: Int): String {
		val builder = StringBuilder()
		for (character in normalize(head(text))) {
			if (builder.length >= limit) {
				break
			}

			val letter = character.isAsciiLetter()
			val digit = character.isAsciiDigit()
			if (!letter && !digit) {
				continue
			}

			if (slots && builder.length < 2 && !letter) {
				continue
			}

			if (slots && builder.length >= 2 && !digit) {
				continue
			}

			builder.append(if (letter) character.uppercaseChar() else character)
		}

		return builder.toString()
	}

	private fun group(raw: String): String {
		if (raw.isEmpty()) {
			return ""
		}

		val grouped = StringBuilder(raw.length + 5)
		for (index in raw.indices) {
			if (index == 6 || index == 10 || index == 14 || index == 18 || index == 22) {
				grouped.append('-')
			}

			grouped.append(raw[index])
		}

		if (raw.length == 6 || raw.length == 10 || raw.length == 14 || raw.length == 18 || raw.length == 22) {
			grouped.append('-')
		}

		return grouped.toString()
	}

	private fun place(formatted: String, kept: Int): Int {
		if (kept <= 0) {
			return 0
		}

		var seen = 0
		for (index in formatted.indices) {
			if (formatted[index] == '-') {
				continue
			}

			seen++
			if (seen != kept) {
				continue
			}

			val next = index + 1
			return if (next < formatted.length && formatted[next] == '-') next + 1 else next
		}

		return formatted.length
	}

	private fun normalize(text: String): String {
		if (text.isEmpty()) {
			return ""
		}

		val builder = StringBuilder(text.length)
		for (character in text) {
			builder.append(normalizeDigit(character))
		}

		return builder.toString()
	}

	private fun normalizeDigit(character: Char): Char {
		val value = character.digitToIntOrNull() ?: return character
		if (value !in 0..9) {
			return character
		}

		return '0' + value
	}

	private fun head(text: String?): String {
		if (text.isNullOrEmpty()) {
			return ""
		}

		return if (text.length <= 256) text else text.substring(0, 256)
	}

	private fun Char.isAsciiLetter(): Boolean = this in 'A'..'Z' || this in 'a'..'z'

	private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

	private data class Source(val text: String, val cursor: Int)
}