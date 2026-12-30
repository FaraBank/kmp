package no1.farabank.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
import no1.farabank.settings.AppLanguage
import no1.farabank.settings.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    private val authenticationProvider: AuthenticationContract,
    private val settings: AppSettings,
) : ViewModel() {
    private val _sessionState = MutableStateFlow<SessionState?>(null)
    private val _loginInProgress = MutableStateFlow(false)
    private val _loginProblem = MutableStateFlow<AuthenticationProblem?>(null)

    val sessionState: StateFlow<SessionState?> = _sessionState.asStateFlow()
    val loginInProgress: StateFlow<Boolean> = _loginInProgress.asStateFlow()
    val loginProblem: StateFlow<AuthenticationProblem?> = _loginProblem.asStateFlow()

    val language: StateFlow<AppLanguage?> = settings.language
    val onboardingCompleted: StateFlow<Boolean> = settings.onboardingCompleted

    init {
        viewModelScope.launch {
            authenticationProvider.sessionFlow().collect { _sessionState.value = it }
        }
        viewModelScope.launch {
            authenticationProvider.loginProblemFlow().collect { _loginProblem.value = it }
        }
        checkState()
    }

    fun checkState() {
        val postValue = authenticationProvider.state()
        _sessionState.value = postValue
    }

	fun login() {
		if (_loginInProgress.value) return
		_loginInProgress.value = true
		_loginProblem.value = null
		viewModelScope.launch {
			try {
				authenticationProvider.login(callback = { checkState() })
				checkState()
			} catch (cancelled: CancellationException) {
				throw cancelled
			} catch (failure: AuthenticationProblemException) {
				_loginProblem.value = failure.problem
			} catch (_: Exception) {
				_loginProblem.value = AuthenticationProblem.Unavailable
			} finally {
				if (_sessionState.value !is SessionState.Authenticated) {
					_loginInProgress.value = false
				}
			}
		}
	}

    fun setLanguage(language: AppLanguage) = settings.setLanguage(language)

    fun completeOnboarding() = settings.completeOnboarding()

    fun logout() {
        // Whoever signs out has already used the app, even if they signed in before onboarding existed.
        settings.completeOnboarding()
        authenticationProvider.logout()
        _loginInProgress.value = false
        _loginProblem.value = null
        checkState()
    }
}