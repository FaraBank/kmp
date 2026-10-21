package no1.farabank.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    private val authenticationProvider: AuthenticationContract
) : ViewModel() {
    private val _sessionState = MutableStateFlow<SessionState?>(null)

    val sessionState: StateFlow<SessionState?> = _sessionState.asStateFlow()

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
		viewModelScope.launch {
			authenticationProvider.login(callback = { checkState() })
			checkState()
		}
	}

    fun logout() {
        authenticationProvider.logout()
        checkState()
    }
}