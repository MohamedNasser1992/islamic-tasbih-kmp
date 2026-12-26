package com.islamic.tasbih.shared.di

import com.islamic.tasbih.shared.data.local.SharedTasbihStore
import com.islamic.tasbih.shared.data.remote.AlAdhanKtorClient
import com.islamic.tasbih.shared.platform.PlatformHaptics
import com.islamic.tasbih.shared.platform.PlatformNotificationScheduler
import com.islamic.tasbih.shared.platform.PlatformSpeechReader
import com.islamic.tasbih.shared.platform.createSharedDataStore
import org.koin.core.context.startKoin
import org.koin.dsl.module

val sharedKoinModule = module {
    single { createSharedDataStore() }
    single { SharedTasbihStore(get()) }
    single { AlAdhanKtorClient() }
    single { PlatformHaptics() }
    single { PlatformSpeechReader() }
    single { PlatformNotificationScheduler() }
}

private var koinStarted = false

fun initSharedKoin() {
    if (koinStarted) return
    runCatching {
        startKoin {
            modules(sharedKoinModule)
        }
        koinStarted = true
    }
}
