package no1.farabank.modules.authentication

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.checking_session
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoadingScreen() {
    Text(text = stringResource(Res.string.checking_session))
}