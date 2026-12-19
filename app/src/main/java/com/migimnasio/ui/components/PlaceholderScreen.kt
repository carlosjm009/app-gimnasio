package com.migimnasio.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.migimnasio.ui.theme.SectionTitle

/** Contenido provisional de una pestaña hasta que se implemente su fase. */
// Compose: un `Box` apila elementos; `contentAlignment` centra el texto.
@Composable
fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = title.uppercase(), style = SectionTitle)
    }
}
