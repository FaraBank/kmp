package no1.farabank.api

/** The API answered 401 or 403 to a request that was sent with a valid token. */
class ApiRejectedException(message: String) : IllegalStateException(message)
