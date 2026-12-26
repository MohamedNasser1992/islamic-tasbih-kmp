package com.islamic.tasbih.shared

import android.os.Build
import java.util.Locale

actual fun platformName(): String = "Android ${Build.VERSION.SDK_INT}"

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun currentLanguageTag(): String = Locale.getDefault().language.ifBlank { "ar" }
