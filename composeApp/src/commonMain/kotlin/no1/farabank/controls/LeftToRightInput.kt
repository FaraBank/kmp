package no1.farabank.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Lays out an input that is written left to right in every language, such as an IBAN.
 * Wrap its label and error with the given function, so they are still read in the direction of the page.
 */
@Composable
fun LeftToRightInput(input: @Composable (inPageDirection: (@Composable () -> Unit) -> @Composable () -> Unit) -> Unit) {
	val pageDirection = LocalLayoutDirection.current
	CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
		input { text ->
			{
				CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
					// The full width lets the text start at the side where the page starts.
					Box(Modifier.fillMaxWidth()) { text() }
				}
			}
		}
	}
}
