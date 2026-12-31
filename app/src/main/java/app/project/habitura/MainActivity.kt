package app.project.habitura

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import app.project.habitura.data.preferences.Settings
import app.project.habitura.ui.navigation.HabituraNav
import app.project.habitura.ui.onboarding.*
import app.project.habitura.ui.theme.HabituraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as HabituraApplication
        setContent {
            val settings by app.settings.settings.collectAsStateWithLifecycle(null as Settings?)
            val dark = settings?.darkTheme == true
            LaunchedEffect(dark) {
                val t = Color.TRANSPARENT
                val bar = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                enableEdgeToEdge(bar, bar)
            }
            HabituraTheme(dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    when {
                        settings == null -> SplashScreen()
                        !settings!!.onboarded -> OnboardingScreen { name ->
                            lifecycleScope.launch {
                                app.settings.setUserName(name)
                                app.settings.setOnboarded()
                            }
                        }
                        settings!!.userName.isBlank() -> NameEntryScreen { name ->
                            lifecycleScope.launch { app.settings.setUserName(name) }
                        }
                        else -> HabituraNav()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Izin alarm presisi / notifikasi mungkin baru saja diubah.
        val app = application as HabituraApplication
        app.scope.launch { app.rescheduleAll() }
    }
}
