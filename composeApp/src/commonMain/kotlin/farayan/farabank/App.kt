package farayan.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import farayan.farabank.modules.authentication.LoginScreen
import farayan.farabank.screens.detail.DetailScreen
import farayan.farabank.screens.list.ListScreen
import farayan.farabank.vm.AppViewModel
import kotlinx.serialization.Serializable

@Serializable
object Login

@Composable
fun App() {
    val viewModel = remember { AppViewModel() }
    val state = viewModel.sessionState.collectAsStateWithLifecycle()

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        Surface {
            val navController: NavHostController = rememberNavController()
            NavHost(navController = navController, startDestination = Login) {
                composable<Login> {
                    LoginScreen()
                }
            }
        }
    }
}
