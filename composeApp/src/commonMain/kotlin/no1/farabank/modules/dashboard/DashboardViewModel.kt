package no1.farabank.modules.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import no1.farabank.Config.FLOW_SUB_TIMEOUT
import no1.farabank.modules.authentication.AuthenticationContract

class DashboardViewModel(
	authentication: AuthenticationContract,
) : ViewModel() {
	val session = authentication.sessionFlow().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(FLOW_SUB_TIMEOUT),
		initialValue = authentication.state(),
	)
}
