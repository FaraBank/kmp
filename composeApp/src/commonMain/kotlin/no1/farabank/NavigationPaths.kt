package no1.farabank

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import no1.farabank.generated.resources.Authenticate_title
import no1.farabank.generated.resources.BankAccountForm_title
import no1.farabank.generated.resources.Dashboard_title
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.add_bank_account
import no1.farabank.generated.resources.app_name
import org.jetbrains.compose.resources.StringResource

@Serializable
sealed class NavigationPaths {
    abstract val title: StringResource
    open val drawerLabel: StringResource get() = title
    @Transient open val drawerIcon: ImageVector = Icons.Filled.Home
    @Transient open val drawerIndex: Int = 0
    @Transient open val drawerSupport: Boolean = false
    open val tabLabel: StringResource get() = title
    @Transient open val tabIcon: ImageVector = Icons.Filled.Home
    @Transient open val tabIndex: Int = 0
    @Transient open val tabSupport: Boolean = false

    /** False for full-screen pages without the app bar, tabs and drawer. */
    @Transient open val scaffoldSupport: Boolean = true

    companion object {
        val entries: List<NavigationPaths>
            get() = listOf(
                Splash,
                Onboarding,
                Authenticate,
                Dashboard,
                BankAccountForm,
            )
    }

    @Serializable
	@SerialName("splash")
	object Splash : NavigationPaths() {
        override val title: StringResource = Res.string.app_name
        override val scaffoldSupport: Boolean = false
    }

    @Serializable
	@SerialName("onboarding")
	object Onboarding : NavigationPaths() {
        override val title: StringResource = Res.string.app_name
        override val scaffoldSupport: Boolean = false
    }

    @Serializable
	@SerialName("auth")
	object Authenticate : NavigationPaths() {
        override val title: StringResource = Res.string.Authenticate_title
    }

    @Serializable
	@SerialName("dashboard")
	object Dashboard : NavigationPaths() {
        override val title: StringResource = Res.string.Dashboard_title
        override val drawerLabel: StringResource = Res.string.Dashboard_title
        override val drawerIcon: ImageVector = Icons.Filled.Home
        override val drawerIndex: Int = 0
        override val drawerSupport: Boolean = true
        override val tabLabel: StringResource = Res.string.Dashboard_title
        override val tabIcon: ImageVector = Icons.Filled.Home
        override val tabIndex: Int = 0
        override val tabSupport: Boolean = true
    }

    @Serializable
	@SerialName("bank/accounts/form")
	object BankAccountForm : NavigationPaths() {
        override val title: StringResource = Res.string.BankAccountForm_title
        override val drawerLabel: StringResource = Res.string.add_bank_account
        override val drawerIcon: ImageVector = Icons.Filled.AccountBalance
        override val drawerIndex: Int = 1
        override val drawerSupport: Boolean = true
        override val tabLabel: StringResource = Res.string.add_bank_account
        override val tabIcon: ImageVector = Icons.Filled.AccountBalance
        override val tabIndex: Int = 1
        override val tabSupport: Boolean = true
    }
}