package no1.farabank.modules.authentication

import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.login_problem_rejected
import no1.farabank.generated.resources.login_problem_unavailable
import org.jetbrains.compose.resources.StringResource

/** Why the user has no session although they did not dismiss the login. */
enum class AuthenticationProblem(val message: StringResource) {
	/** Keycloak accepted the user, but the API did not. */
	Rejected(Res.string.login_problem_rejected),

	/** The login could not be completed, for example without a connection. */
	Unavailable(Res.string.login_problem_unavailable);

	companion object {
		/** The API answers 204 when it treats a signed-in user as anonymous. */
		fun ofProfileStatus(status: Int): AuthenticationProblem = when (status) {
			204, 401, 403 -> Rejected
			else -> Unavailable
		}
	}
}

class AuthenticationProblemException(
	val problem: AuthenticationProblem,
	message: String,
) : Exception(message)
