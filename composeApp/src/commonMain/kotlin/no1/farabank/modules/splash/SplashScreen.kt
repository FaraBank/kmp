package no1.farabank.modules.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Shown while the saved session is read. Empty for now. */
@Composable
fun SplashScreen() {
	Box(Modifier.fillMaxSize().testTag("splash"))
}
