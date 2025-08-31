package farayan.farabank.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module{
    single {
        DatabaseDriverFactory()
    }
}

fun initKoin(){
    startKoin {
        modules(targetModule() + commonModule)
    }
}