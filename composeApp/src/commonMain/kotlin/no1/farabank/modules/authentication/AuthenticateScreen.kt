package no1.farabank.modules.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.login_or_register
import no1.farabank.generated.resources.retry
import no1.farabank.vm.AppViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun AuthenticateScreen(viewModel: AppViewModel) {
	val loginInProgress by viewModel.loginInProgress.collectAsState()
	val problem by viewModel.loginProblem.collectAsState()
	Column(
		modifier = Modifier.fillMaxSize(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center
	) {
		problem?.let {
			Text(
				text = stringResource(it.message),
				color = MaterialTheme.colorScheme.error,
				textAlign = TextAlign.Center,
				modifier = Modifier.padding(24.dp).testTag("login-problem"),
			)
		}
		Button(
			onClick = viewModel::login,
			enabled = !loginInProgress,
		) {
			Box(contentAlignment = Alignment.Center) {
				Text(
					text = stringResource(if (problem == null) Res.string.login_or_register else Res.string.retry),
					modifier = Modifier.alpha(if (loginInProgress) 0f else 1f),
				)
				if (loginInProgress) {
					CircularProgressIndicator(
						modifier = Modifier.size(18.dp),
						color = LocalContentColor.current,
						strokeWidth = 2.dp,
						strokeCap = StrokeCap.Round,
					)
				}
			}
		}
	}
}