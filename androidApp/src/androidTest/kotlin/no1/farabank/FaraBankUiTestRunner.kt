package no1.farabank

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class FaraBankUiTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, className: String, context: Context): Application {
        return super.newApplication(cl, UiTestApplication::class.java.name, context)
    }
}
