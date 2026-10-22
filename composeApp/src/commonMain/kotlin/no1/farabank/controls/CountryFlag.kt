package no1.farabank.controls

fun countryFlag(value: String): String? {
	if (value.length < 2) {
		return null
	}

	val first = value[0].uppercaseChar()
	val second = value[1].uppercaseChar()
	if (first !in 'A'..'Z' || second !in 'A'..'Z') {
		return null
	}

	return buildString {
		appendRegionalIndicator(first)
		appendRegionalIndicator(second)
	}
}

private fun StringBuilder.appendRegionalIndicator(letter: Char) {
	val value = 0x1F1E6 + (letter - 'A') - 0x10000
	append(((value ushr 10) + 0xD800).toChar())
	append(((value and 0x3FF) + 0xDC00).toChar())
}
