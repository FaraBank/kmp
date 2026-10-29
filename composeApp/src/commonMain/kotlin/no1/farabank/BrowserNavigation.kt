package no1.farabank

import androidx.compose.runtime.Composable
import androidx.navigation.NavController

@Composable
expect fun BindNavigationToBrowser(navController: NavController)
