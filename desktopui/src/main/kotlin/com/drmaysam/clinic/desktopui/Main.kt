package com.drmaysam.clinic.desktopui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

@Composable
fun DrMaysamDesktopApp(store: ClinicDesktopStore) {
    DrMaysamTheme(language = store.settings.language) {
        when {
            store.showSplash && !store.hasCompletedSplashThisLaunch -> SplashScreen(
                store = store,
                onFinished = { store.completeSplash() }
            )
            store.currentUser == null -> PinAuthScreen(store)
            else -> DesktopWorkspaceShell(store)
        }
    }
}

fun main() = application {
    val store = remember { ClinicDesktopStore(initializeAsync = true) }
    DisposableEffect(Unit) {
        onDispose { store.close() }
    }

    val windowState = rememberWindowState(
        width = 1366.dp,
        height = 840.dp,
        placement = WindowPlacement.Maximized
    )

    Window(
        onCloseRequest = {
            store.close()
            exitApplication()
        },
        state = windowState,
        title = "DR. MAYSAM — د. ميسم ماهر حج حمدو | Dental Clinic Management System"
    ) {
        DrMaysamDesktopApp(store)
    }
}
