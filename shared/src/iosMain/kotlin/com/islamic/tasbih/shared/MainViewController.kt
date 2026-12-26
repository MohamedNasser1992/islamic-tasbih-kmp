package com.islamic.tasbih.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.islamic.tasbih.shared.di.initSharedKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initSharedKoin()
    return ComposeUIViewController {
        SharedTasbihApp()
    }
}
