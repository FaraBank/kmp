package no1.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import no1.farabank.modules.bankaccount.form.BankAccountFormScreen
import no1.farabank.modules.dashboard.DashboardScreen
import no1.farabank.modules.onboarding.OnboardingScreen
import no1.farabank.modules.splash.SplashScreen
import no1.farabank.scaffold.AppScaffold
import no1.farabank.settings.AppLanguage
import no1.farabank.vm.AppViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val viewModel: AppViewModel = koinViewModel()
    val state = viewModel.sessionState.collectAsStateWithLifecycle()

    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        LocalizedContent(language ?: AppLanguage.ofDevice()) {
            Surface(modifier = Modifier.fillMaxSize()) {
                val navController: NavHostController = rememberNavController()
                val currentEntry by navController.currentBackStackEntryAsState()
                val destination = currentEntry?.destination
                val path = destination.navigationPath()
                val signedIn = path is NavigationPaths.Dashboard || path is NavigationPaths.BankAccountForm
                val title = stringResource(path.title)
                // The dashboard is the root: other pages open on top of it, and never on top of each other.
                val navigate: (NavigationPaths) -> Unit = { target ->
                    navController.navigate(target) {
                        popUpTo(NavigationPaths.Dashboard) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                val paths = if (signedIn) NavigationPaths.entries else emptyList()

                AppScaffold(
                    title = title,
                    current = path,
                    canNavigateBack = signedIn && navController.previousBackStackEntry != null,
                    onNavigateBack = { navController.popBackStack() },
                    paths = paths,
                    onNavigate = navigate,
                    userName = (state.value as? SessionState.Authenticated)?.user?.name,
                    onLanguageChange = viewModel::setLanguage,
                    onLogout = viewModel::logout,
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = NavigationPaths.Splash,
                        modifier = Modifier.padding(padding).padding(5.dp).fillMaxSize(),
                    ) {
                        composable<NavigationPaths.Splash> {
                            SplashScreen()
                        }
                        composable<NavigationPaths.Onboarding> {
                            OnboardingScreen(onFinish = viewModel::completeOnboarding)
                        }
                        composable<NavigationPaths.Authenticate> {
                            AuthenticateScreen(viewModel)
                        }
                        composable<NavigationPaths.Dashboard> {
                            DashboardScreen(onNavigate = navigate)
                        }
                        composable<NavigationPaths.BankAccountForm> {
                            BankAccountFormScreen(
                                onAccountPersisted = {
                                    navigate(NavigationPaths.Dashboard)
                                },
                            )
                        }
                    }

                    BindNavigationToBrowser(navController)

                    val start = when (state.value) {
                        is SessionState.Authenticated -> NavigationPaths.Dashboard
                        is SessionState.Unauthenticated ->
                            if (onboardingCompleted) NavigationPaths.Authenticate else NavigationPaths.Onboarding
                        null -> NavigationPaths.Splash
                    }
                    LaunchedEffect(state.value, start) {
                        navController.navigate(start) {
                            popUpTo(0)
                        }
                    }
                }
            }
        }
    }
}

private fun NavDestination?.navigationPath(): NavigationPaths {
    val destination = this ?: return NavigationPaths.Splash
    return when {
        destination.hasRoute<NavigationPaths.Splash>() -> NavigationPaths.Splash
        destination.hasRoute<NavigationPaths.Onboarding>() -> NavigationPaths.Onboarding
        destination.hasRoute<NavigationPaths.Authenticate>() -> NavigationPaths.Authenticate
        destination.hasRoute<NavigationPaths.Dashboard>() -> NavigationPaths.Dashboard
        destination.hasRoute<NavigationPaths.BankAccountForm>() -> NavigationPaths.BankAccountForm
        else -> NavigationPaths.Splash
    }
}
