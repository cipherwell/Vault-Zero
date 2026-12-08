package com.cipherwell.vaultzero.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.runtime.rememberCoroutineScope
import java.awt.Dimension

fun main() = application {
    val windowState = rememberWindowState(width = 1180.dp, height = 820.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "VaultZero",
        state = windowState,
    ) {
        window.minimumSize = Dimension(920, 640)
        val scope = rememberCoroutineScope()
        val controller = androidx.compose.runtime.remember { VaultController(scope) }
        VaultZeroTheme(controller.darkTheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ) {
                App(controller)
            }
        }
    }
}
