package com.islamic.tasbih.shared

import platform.Foundation.NSDate
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIDevice

actual fun platformName(): String =
    "${UIDevice.currentDevice.systemName()} ${UIDevice.currentDevice.systemVersion}"

actual fun currentTimeMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun currentLanguageTag(): String {
    val first = NSLocale.preferredLanguages.firstOrNull() as? String ?: "ar"
    return first.substringBefore("-").substringBefore("_").ifBlank { "ar" }
}
