package org.forumidea.free

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import org.forumidea.free.data.AppState
import org.forumidea.free.ui.ForumApp
import org.forumidea.free.ui.theme.ForumTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = AppState(applicationContext)
        setContent {
            ForumTheme(darkTheme = app.isDarkTheme(isSystemInDarkTheme())) {
                ForumApp(app)
            }
        }
    }
}
