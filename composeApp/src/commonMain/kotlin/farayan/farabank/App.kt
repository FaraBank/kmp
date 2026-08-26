package farayan.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import farayan.farabank.modules.authentication.LoadingScreen
import farayan.farabank.modules.authentication.LoginScreen
import farayan.farabank.vm.AppViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object AuthenticationLoading

@Serializable
object AuthenticationLogin

@Composable
fun App() {
    val viewModel: AppViewModel = koinViewModel()
    val state = viewModel.sessionState.collectAsStateWithLifecycle()

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        Surface {
            val navController: NavHostController = rememberNavController()
            NavHost(navController = navController, startDestination = AuthenticationLoading) {
                composable<AuthenticationLoading> {
                    LoadingScreen()
                }
                composable<AuthenticationLogin> {
                    LoginScreen()
                }
            }
        }
    }
}
