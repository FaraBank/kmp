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
		appendCodePoint(0x1F1E6 + (first - 'A'))
		appendCodePoint(0x1F1E6 + (second - 'A'))
	}
}
