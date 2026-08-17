package farayan.farabank.vm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import farayan.farabank.commons.SessionState
import farayan.farabank.commons.SessionState.Loading
import farayan.farabank.contracts.SessionManagerContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(private val sessionManagerProvider: SessionManagerContract) : ViewModel() {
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
}