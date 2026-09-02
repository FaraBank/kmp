package farayan.farabank.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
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
        checkState()
    }

    private fun checkState() {
        viewModelScope.launch {
            _sessionState.value = authenticationProvider.state()
        }
    }

    fun login() {
        viewModelScope.launch {
            authenticationProvider.loginStart()
        }
    }
}