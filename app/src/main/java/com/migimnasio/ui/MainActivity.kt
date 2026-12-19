package com.migimnasio.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.migimnasio.ui.theme.MiGimnasioTheme

/** Punto de entrada: la única Activity. Todas las pantallas se dibujan dentro con Compose. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        // Compose: `setContent` sustituye a los layouts XML. La interfaz se describe con
        // funciones; MiGimnasioTheme aplica colores y letras a todo lo que envuelve.
        setContent {
            MiGimnasioTheme {
                MainScreen()
            }
        }
    }
}
