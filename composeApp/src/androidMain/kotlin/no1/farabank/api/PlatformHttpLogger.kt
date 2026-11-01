package no1.farabank.api

import android.util.Log
import io.ktor.client.plugins.logging.Logger

internal actual val platformHttpLogger: Logger = object : Logger {
	override fun log(message: String) {
		var start = 0
		while (start < message.length) {
			val end = minOf(start + LOG_CHUNK, message.length)
			Log.i(LOG_TAG, message.substring(start, end))
			start = end
		}
	}
}

private const val LOG_TAG = "Ktor Client"
private const val LOG_CHUNK = 4000
