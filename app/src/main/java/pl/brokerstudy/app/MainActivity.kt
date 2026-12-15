package pl.brokerstudy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.brokerstudy.app.ui.AppNav
import pl.brokerstudy.app.ui.theme.BrokerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as BrokerApp).repository
        setContent { BrokerTheme { AppNav(repo) } }
    }
}
