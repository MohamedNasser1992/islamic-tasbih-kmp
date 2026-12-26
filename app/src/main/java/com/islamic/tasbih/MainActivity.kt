package com.islamic.tasbih

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AppDeepLinkRequest
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.ui.navigation.TasbihAppRoot
import com.islamic.tasbih.ui.navigation.TasbihDestination
import com.islamic.tasbih.ui.theme.IslamicTasbihTheme
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        const val EXTRA_PRAYER_SUBTAB = "extra_prayer_subtab"
        const val EXTRA_QURAN_TARGET = "extra_quran_target"
    }

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    private var deepLinkRequestState by mutableStateOf<AppDeepLinkRequest?>(null)

    private fun extractDeepLink(intent: Intent?): AppDeepLinkRequest? {
        val route = intent?.getStringExtra(EXTRA_OPEN_ROUTE)?.takeIf { it.isNotBlank() }
            ?: return null
        val prayerSubTab = if (intent.hasExtra(EXTRA_PRAYER_SUBTAB)) {
            intent.getIntExtra(EXTRA_PRAYER_SUBTAB, 0)
        } else {
            null
        }
        val quranTarget = intent.getStringExtra(EXTRA_QURAN_TARGET)?.let { raw ->
            runCatching { QuranLaunchTarget.valueOf(raw) }.getOrNull()
        }
        return AppDeepLinkRequest(
            route = route,
            prayerSubTab = prayerSubTab,
            quranTarget = quranTarget
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkRequestState = extractDeepLink(intent)

        // Default to Arabic RTL primary UI on first launch unless already configured
        lifecycleScope.launch {
            val isFirstLaunch = settingsRepository.markInitialLocaleApplied()
            if (isFirstLaunch && AppCompatDelegate.getApplicationLocales().isEmpty) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))
            }
        }

        setContent {
            IslamicTasbihTheme {
                var showNotificationRationale by remember { mutableStateOf(false) }
                var checkedNotificationRationale by rememberSaveable { mutableStateOf(false) }
                var activeRoute by remember { mutableStateOf<String?>(null) }

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ ->
                    showNotificationRationale = false
                }

                // Defer Android 13+ notification rationale until user enters the primary Tasbih screen
                LaunchedEffect(activeRoute) {
                    if (!checkedNotificationRationale &&
                        activeRoute == TasbihDestination.Tasbih.route
                    ) {
                        checkedNotificationRationale = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                showNotificationRationale = true
                            }
                        }
                    }
                }

                TasbihAppRoot(
                    deepLinkRequest = deepLinkRequestState,
                    onDeepLinkConsumed = { deepLinkRequestState = null },
                    onActiveRouteChanged = { route -> activeRoute = route }
                )

                if (showNotificationRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    AlertDialog(
                        onDismissRequest = { showNotificationRationale = false },
                        title = {
                            Text(
                                text = stringResource(R.string.perm_notif_rationale_title),
                                modifier = Modifier.semantics { heading() }
                            )
                        },
                        text = {
                            Text(text = stringResource(R.string.perm_notif_rationale_body))
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showNotificationRationale = false
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.perm_allow))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showNotificationRationale = false },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)?.let { request ->
            deepLinkRequestState = request
        }
    }

    override fun onStop() {
        super.onStop()
        widgetUpdater.updateAll()
    }
}
