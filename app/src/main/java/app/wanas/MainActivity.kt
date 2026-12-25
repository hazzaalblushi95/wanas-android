package app.wanas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.wanas.data.DeepLinks
import app.wanas.ui.WanasApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // رابط عميق: wanas://post/<id> أو wanas://u/<username>
        DeepLinks.handle(intent?.dataString)
        setContent { WanasApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinks.handle(intent.dataString)
    }
}
