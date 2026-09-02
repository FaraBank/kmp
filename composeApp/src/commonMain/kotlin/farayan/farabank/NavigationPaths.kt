package farayan.farabank

import kotlinx.serialization.Serializable

@Serializable
sealed class NavigationPaths {
    @Serializable object Preparing : NavigationPaths()
    @Serializable object Home : NavigationPaths()
    @Serializable object Authenticating : NavigationPaths()
}