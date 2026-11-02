package no1.farabank.modules.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import no1.farabank.NavigationPaths
import no1.farabank.commons.SessionState
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.add_bank_account
import no1.farabank.generated.resources.Dashboard_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(onNavigate: (NavigationPaths) -> Unit = {}) {
	val vm: DashboardViewModel = koinViewModel()
	var enabled = remember { true }

	Column(
		modifier = Modifier.fillMaxSize(),
		verticalArrangement = Arrangement.Center,
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Button(
			onClick = {
				enabled = false
				onNavigate(NavigationPaths.BankAccountForm)
			},
			modifier = Modifier.testTag("add-bank-account"),
			enabled = enabled,
		) {
			Text(stringResource(Res.string.add_bank_account))
		}
	}
}
