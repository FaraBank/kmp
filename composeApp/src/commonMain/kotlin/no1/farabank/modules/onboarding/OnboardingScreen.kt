package no1.farabank.modules.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.get_started
import org.jetbrains.compose.resources.stringResource

/** Shown once, before the first login. Empty for now, apart from the way out. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
	Box(Modifier.fillMaxSize().padding(24.dp).testTag("onboarding")) {
		Button(
			onClick = onFinish,
			modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag("finish-onboarding"),
		) {
			Text(stringResource(Res.string.get_started))
		}
	}
}
