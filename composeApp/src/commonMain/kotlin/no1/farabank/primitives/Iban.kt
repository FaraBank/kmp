package no1.farabank.primitives

import kotlin.text.CharCategory

class Iban private constructor(
	val code: String,
	val number: String,
) {
	val value: String get() = code + number

	companion object {
		fun tryParse(value: String?): Iban? {
			if (value.isNullOrEmpty() || value.length < 2) {
				return null
			}

			val code = value.take(2)
			val numbers = buildString(value.length) {
				for (character in value) {
					if (character.isDigit()) {
						append(character)
					}
				}
			}
			val combined = code + numbers
			if (combined.length != 26 || !combined[0].isWord() || !combined[1].isWord()) {
				return null
			}

			for (index in 2 until combined.length) {
				if (!combined[index].isDigit()) {
					return null
				}
			}

			return Iban(code, numbers)
		}

		private fun Char.isWord(): Boolean {
			return isLetterOrDigit() || category == CharCategory.CONNECTOR_PUNCTUATION
		}
	}
}
