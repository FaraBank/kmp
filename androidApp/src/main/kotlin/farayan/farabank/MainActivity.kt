package farayan.farabank

import android.app.Activity
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        dumpBundle(savedInstanceState)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LaunchedEffect(isSystemInDarkTheme()) {
                enableEdgeToEdge()
            }
            App()
        }
    }

    fun Activity.dumpBundle(bundle: Bundle?) {
        bundle ?: return

        for (key in bundle.keySet()) {
            Log.d("ActivityBundle", "$key = ${bundle.get(key)}")
        }
    }
}
