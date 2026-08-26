package farayan.farabank

import kotlinx.serialization.Serializable

@Serializable
sealed class NavigationPaths {
    @Serializable object AuthenticationLoading : NavigationPaths()
    @Serializable object Home : NavigationPaths()
    @Serializable object Login : NavigationPaths()
}