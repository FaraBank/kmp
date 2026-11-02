package no1.farabank

import android.app.Application
import no1.farabank.di.appModule
import no1.farabank.di.commonModule
import no1.farabank.di.targetModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class FaraBankApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@FaraBankApp)
            modules(appModule() + targetModule() + commonModule)
        }
    }
}