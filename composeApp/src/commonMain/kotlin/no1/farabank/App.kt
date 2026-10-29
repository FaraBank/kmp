package no1.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticateScreen
import no1.farabank.modules.authentication.LoadingScreen
import no1.farabank.modules.bankaccount.form.BankAccountFormScreen
import no1.farabank.modules.dashboard.DashboardScreen
import no1.farabank.scaffold.AppScaffold
import no1.farabank.vm.AppViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

@Composable
fun App() {
    val viewModel: AppViewModel = koinViewModel()
    val state = viewModel.sessionState.collectAsStateWithLifecycle()

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        LocalizedContent {
            Surface(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(5.dp)) {
                val navController: NavHostController = rememberNavController()
                val currentEntry by navController.currentBackStackEntryAsState()
                val destination = currentEntry?.destination
                val path = destination.navigationPath()
                val signedIn = path is NavigationPaths.Dashboard || path is NavigationPaths.BankAccountForm
                val title = stringResource(path.title)
                val navigate: (NavigationPaths) -> Unit = { target ->
                    val from = path
                    navController.navigate(target) {
                        if (from.backable()) {
                            popUpTo(target) { inclusive = false }
                        } else {
                            popUpTo(from) { inclusive = true }
                        }
                        launchSingleTop = true
                    }
                }
                val paths = if (signedIn) NavigationPaths.entries else emptyList()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                AppScaffold(
                    title = title,
                    current = path,
                    canNavigateBack = signedIn && navController.previousBackStackEntry != null,
                    onNavigateBack = { navController.popBackStack() },
                    paths = paths,
                    onNavigate = navigate,
                    snackbarHostState = snackbarHostState,
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = NavigationPaths.Preparing,
                        modifier = Modifier.padding(padding).fillMaxSize(),
                    ) {
                        composable<NavigationPaths.Preparing> {
                            LoadingScreen()
                        }
                        composable<NavigationPaths.Authenticate> {
                            AuthenticateScreen(viewModel)
                        }
                        composable<NavigationPaths.Dashboard> {
                            DashboardScreen(onNavigate = navigate)
                        }
                        composable<NavigationPaths.BankAccountForm> {
                            BankAccountFormScreen(
                                onServerPersistFailed = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                },
                                onAccountPersisted = {
                                    navigate(NavigationPaths.Dashboard)
                                },
                            )
                        }
                    }

                    BindNavigationToBrowser(navController)

                    LaunchedEffect(state.value) {
                        when (state.value) {
                            is SessionState.Unauthenticated -> {
                                navController.navigate(NavigationPaths.Authenticate) {
                                    popUpTo(0)
                                }
                            }

                            is SessionState.Authenticated -> {
                                navController.navigate(NavigationPaths.Dashboard) {
                                    popUpTo(0)
                                }
                            }

                            else -> {
                                navController.navigate(NavigationPaths.Preparing) {
                                    popUpTo(0)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun NavDestination?.navigationPath(): NavigationPaths {
    val destination = this ?: return NavigationPaths.Preparing
    return when {
        destination.hasRoute<NavigationPaths.Preparing>() -> NavigationPaths.Preparing
        destination.hasRoute<NavigationPaths.Authenticate>() -> NavigationPaths.Authenticate
        destination.hasRoute<NavigationPaths.Dashboard>() -> NavigationPaths.Dashboard
        destination.hasRoute<NavigationPaths.BankAccountForm>() -> NavigationPaths.BankAccountForm
        else -> NavigationPaths.Preparing
    }
}
