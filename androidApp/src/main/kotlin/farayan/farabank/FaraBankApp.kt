package farayan.farabank

import android.app.Application
import farayan.farabank.di.appModule
import farayan.farabank.di.commonModule
import farayan.farabank.di.targetModule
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