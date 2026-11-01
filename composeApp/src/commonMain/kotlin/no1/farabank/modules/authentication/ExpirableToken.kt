package no1.farabank.modules.authentication

import kotlinx.serialization.Serializable

@Serializable
data class ExpirableToken(val token: String, val expires: Long)