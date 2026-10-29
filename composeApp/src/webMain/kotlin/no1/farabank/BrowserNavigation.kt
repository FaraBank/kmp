package no1.farabank

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.NavController
import androidx.navigation.bindToBrowserNavigation

@OptIn(ExperimentalBrowserHistoryApi::class)
@Composable
actual fun BindNavigationToBrowser(navController: NavController) {
	LaunchedEffect(navController) {
		navController.bindToBrowserNavigation()
	}
}
