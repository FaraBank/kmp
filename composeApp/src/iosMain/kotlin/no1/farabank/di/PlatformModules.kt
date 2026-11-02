package no1.farabank.di

import no1.farabank.modules.authenticate.IosAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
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
