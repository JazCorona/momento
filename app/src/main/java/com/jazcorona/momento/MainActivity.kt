package com.jazcorona.momento

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jazcorona.momento.ui.CameraScreen
import com.jazcorona.momento.ui.DetailScreen
import com.jazcorona.momento.ui.MomentoTheme
import com.jazcorona.momento.ui.MomentsScreen

sealed interface Screen {
    data object Camera : Screen
    data object Moments : Screen
    data class Detail(val id: Long) : Screen
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_SOURCE = "source"
        const val EXTRA_DURATION = "duration"
    }

    /** Momento en que el usuario pidió abrir la cámara; se usa para medir apertura → visor listo. */
    var openedAt: Long = SystemClock.elapsedRealtime()
        private set

    private var screen by mutableStateOf<Screen>(Screen.Camera)

    /** Cambia cada vez que se pide abrir la cámara, para que la duración elegida desde el widget se aplique. */
    private var launchId by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        openedAt = SystemClock.elapsedRealtime()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyRequestedDuration(intent)
        logOpen(intent, cold = savedInstanceState == null)

        val app = application as MomentoApp
        setContent {
            MomentoTheme {
                BackHandler(enabled = screen != Screen.Camera) {
                    screen = when (val s = screen) {
                        is Screen.Detail -> Screen.Moments
                        else -> Screen.Camera
                    }
                }
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen",
                ) { s ->
                    when (s) {
                        Screen.Camera -> CameraScreen(
                            app = app,
                            openedAt = { openedAt },
                            launchId = launchId,
                            onOpenMoments = { screen = Screen.Moments },
                        )
                        Screen.Moments -> MomentsScreen(
                            app = app,
                            onOpen = { screen = Screen.Detail(it) },
                            onCamera = { screen = Screen.Camera },
                        )
                        is Screen.Detail -> DetailScreen(
                            app = app,
                            id = s.id,
                            onClose = { screen = Screen.Moments },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openedAt = SystemClock.elapsedRealtime()
        screen = Screen.Camera
        applyRequestedDuration(intent)
        launchId++
        logOpen(intent, cold = false)
    }

    private fun applyRequestedDuration(intent: Intent?) {
        val name = intent?.getStringExtra(EXTRA_DURATION) ?: return
        val d = com.jazcorona.momento.data.Duration.entries.firstOrNull { it.name == name } ?: return
        (application as MomentoApp).prefs.defaultDuration = d
    }

    private fun logOpen(intent: Intent?, cold: Boolean) {
        val source = intent?.getStringExtra(EXTRA_SOURCE) ?: "launcher"
        (application as MomentoApp).repository.events.log("open", "$source${if (cold) ":cold" else ":warm"}")
    }
}
