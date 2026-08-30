package farayan.farabank.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import farayan.farabank.api.models.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.SessionManagerContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    private val sessionManagerProvider: SessionManagerContract
) : ViewModel() {
    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)

    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch {
            _sessionState.value = sessionManagerProvider.status()
        }
    }

    fun login() {
        viewModelScope.launch {
            try {
                sessionManagerProvider.login()

                _sessionState.value = SessionState.Authenticated(LoggedInUser("", "", "", "", null), "")
            } catch (e: Exception) {
                _sessionState.value = SessionState.AuthenticationNeeded
            }
        }
    }
}