package no1.farabank.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    private val authenticationProvider: AuthenticationContract
) : ViewModel() {
    private val _sessionState = MutableStateFlow<SessionState?>(null)
    private val _loginInProgress = MutableStateFlow(false)

    val sessionState: StateFlow<SessionState?> = _sessionState.asStateFlow()
    val loginInProgress: StateFlow<Boolean> = _loginInProgress.asStateFlow()

    init {
        viewModelScope.launch {
            authenticationProvider.sessionFlow().collect { _sessionState.value = it }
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
		viewModelScope.launch {
			try {
				authenticationProvider.login(callback = { checkState() })
				checkState()
			} catch (cancelled: CancellationException) {
				throw cancelled
			} catch (_: Exception) {
				// The prompt was dismissed, or login failed before a session existed.
			} finally {
				if (_sessionState.value !is SessionState.Authenticated) {
					_loginInProgress.value = false
				}
			}
		}
	}

    fun logout() {
        authenticationProvider.logout()
        _loginInProgress.value = false
        checkState()
    }
}