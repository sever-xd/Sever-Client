package dev.sever.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.sever.client.ui.SeverApp
import dev.sever.client.ui.theme.SeverTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SeverTheme { SeverApp() } }
    }
}
