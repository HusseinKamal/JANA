package com.hussein.jana

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.app_name
import com.hussein.jana.di.initKoin
import org.jetbrains.compose.resources.stringResource

fun main() {
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(Res.string.app_name),
        ) {
            App()
        }
    }
}
