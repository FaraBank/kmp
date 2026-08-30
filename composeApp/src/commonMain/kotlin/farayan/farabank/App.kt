package farayan.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.LoadingScreen
import farayan.farabank.modules.authentication.LoginScreen
import farayan.farabank.vm.AppViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val viewModel: AppViewModel = koinViewModel()
    val state = viewModel.sessionState.collectAsStateWithLifecycle()

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        Surface(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(5.dp)) {
            val navController: NavHostController = rememberNavController()
            NavHost(navController = navController, startDestination = NavigationPaths.AuthenticationLoading) {
                composable<NavigationPaths.AuthenticationLoading> {
                    LoadingScreen()
                }
                composable<NavigationPaths.Login> {
                    LoginScreen(viewModel)
                }
                composable<NavigationPaths.Home> {
                    HomeScreen()
                }
            }

            LaunchedEffect(state) {
                when (state.value) {
                    is SessionState.Loading -> {
                        navController.navigate(NavigationPaths.AuthenticationLoading) {
                            popUpTo(0)
                        }
                    }

                    is SessionState.AuthenticationNeeded -> {
                        navController.navigate(NavigationPaths.Login) {
                            popUpTo(0)
                        }
                    }

                    is SessionState.Authenticated -> {
                        navController.navigate(NavigationPaths.Home) {
                            popUpTo(0)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}
