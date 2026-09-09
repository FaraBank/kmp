package farayan.farabank.di

import farayan.farabank.modules.auth.IosAuthenticationService
import farayan.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

actual fun targetModule(): Module = module {
    single {
        DatabaseDriverFactory()
    }
    factory<UIViewController> { UIApplication.sharedApplication.keyWindow?.rootViewController ?: throw Exception() }
    factory<AuthenticationContract> { IosAuthenticationService(get()) }
}
