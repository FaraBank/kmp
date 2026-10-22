package no1.farabank.utility

fun CharSequence?.isUseful(): Boolean {
	return !this.isNullOrBlank()
}

fun CharSequence?.isUseless(): Boolean {
	return this.isNullOrBlank()
}