package com.islamic.tasbih.ui.screens.qibla

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.provider.Settings
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.SensorAccuracyLevel
import com.islamic.tasbih.domain.usecase.QiblaLocationState
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.QiblaCalculator
import com.islamic.tasbih.ui.components.CityPickerDialog
import com.islamic.tasbih.ui.components.QiblaCompass
import com.islamic.tasbih.ui.theme.minAccessibleTouchTarget
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QiblaScreen(
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: QiblaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val locale = Locale.getDefault()
    val minTouch = minAccessibleTouchTarget()

    var showCityPicker by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshLocation()
    }

    // Register Sensor.TYPE_ROTATION_VECTOR cleanly on lifecycle RESUME/PAUSE
    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (sensorManager == null || rotationSensor == null) {
            viewModel.setSensorAvailable(false)
            onDispose { }
        } else {
            viewModel.setSensorAvailable(true)
            var smoothSin = 0.0
            var smoothCos = 1.0
            var initialized = false
            var lastUiUpdateMs = 0L
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

                    val displayRotation = getDisplayRotation(context)
                    when (displayRotation) {
                        Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                            rotationMatrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix
                        )
                        Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                            rotationMatrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix
                        )
                        Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                            rotationMatrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix
                        )
                        else -> System.arraycopy(rotationMatrix, 0, remappedMatrix, 0, 9)
                    }

                    SensorManager.getOrientation(remappedMatrix, orientationAngles)
                    val rawAzimuthRad = orientationAngles[0].toDouble()

                    // Circular exponential smoothing avoids 0/360 jump
                    val alpha = 0.18
                    if (!initialized) {
                        smoothSin = sin(rawAzimuthRad)
                        smoothCos = cos(rawAzimuthRad)
                        initialized = true
                    } else {
                        smoothSin = smoothSin * (1.0 - alpha) + sin(rawAzimuthRad) * alpha
                        smoothCos = smoothCos * (1.0 - alpha) + cos(rawAzimuthRad) * alpha
                    }
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastUiUpdateMs >= 33L) {
                        lastUiUpdateMs = nowMs
                        val smoothedDeg = Math.toDegrees(atan2(smoothSin, smoothCos))
                        viewModel.updateHeading(smoothedDeg)
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    val level = when (accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracyLevel.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracyLevel.MEDIUM
                        else -> SensorAccuracyLevel.LOW
                    }
                    viewModel.updateAccuracy(level)
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        sensorManager.registerListener(
                            listener,
                            rotationSensor,
                            SensorManager.SENSOR_DELAY_UI
                        )
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        sensorManager.unregisterListener(listener)
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                sensorManager.registerListener(
                    listener,
                    rotationSensor,
                    SensorManager.SENSOR_DELAY_UI
                )
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                sensorManager.unregisterListener(listener)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.qibla_title),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshLocation() },
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.refresh)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.defaultMinSize(minWidth = minTouch, minHeight = minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val loc = state.locationState) {
                null -> {
                    if (state.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                QiblaLocationState.PermissionDenied,
                QiblaLocationState.Unavailable -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.prayer_location_missing_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.prayer_location_missing_body),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (loc is QiblaLocationState.PermissionDenied) {
                                    Button(
                                        onClick = {
                                            permissionLauncher.launch(
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                    ) {
                                        Text(stringResource(R.string.prayer_grant_location))
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                ) {
                                    Text(stringResource(R.string.prayer_open_location_settings))
                                }
                                OutlinedButton(
                                    onClick = { showCityPicker = true },
                                    modifier = Modifier.defaultMinSize(minHeight = minTouch)
                                ) {
                                    Text(stringResource(R.string.prayer_choose_city))
                                }
                            }
                        }
                    }
                }

                is QiblaLocationState.Ready -> {
                    val bearingInt = loc.bearingDegrees.roundToInt() % 360
                    val headingInt = state.deviceHeadingDegrees.roundToInt() % 360
                    val signedDelta = QiblaCalculator.shortestAngleDelta(
                        currentHeadingDeg = state.deviceHeadingDegrees,
                        qiblaBearingDeg = loc.bearingDegrees
                    )
                    val isAligned = state.hasCompassSensor && abs(signedDelta) <= 5.0

                    val bearingStr = ArabicFormatter.formatNumber(bearingInt, locale)
                    val headingStr = ArabicFormatter.formatNumber(headingInt, locale)
                    val distanceStr = ArabicFormatter.formatNumber(loc.distanceKm, locale)

                    val guidanceText = when {
                        !state.hasCompassSensor -> stringResource(R.string.qibla_bearing_cd, bearingStr)
                        isAligned -> stringResource(R.string.qibla_aligned)
                        signedDelta > 0 -> stringResource(
                            R.string.qibla_turn_right,
                            ArabicFormatter.formatNumber(abs(signedDelta).roundToInt(), locale)
                        )
                        else -> stringResource(
                            R.string.qibla_turn_left,
                            ArabicFormatter.formatNumber(abs(signedDelta).roundToInt(), locale)
                        )
                    }

                    // Throttled live announcement (> 5° change) for TalkBack users
                    var lastAnnouncedDelta by remember { mutableDoubleStateOf(signedDelta) }
                    var lastAnnounceTime by remember { mutableLongStateOf(0L) }
                    var politeAnnouncement by remember { mutableStateOf(guidanceText) }

                    LaunchedEffect(bearingInt, signedDelta, state.hasCompassSensor) {
                        val now = System.currentTimeMillis()
                        val deltaDiff = abs(signedDelta - lastAnnouncedDelta)
                        if (lastAnnounceTime == 0L || (deltaDiff > 5.0 && now - lastAnnounceTime >= 1500L)) {
                            lastAnnouncedDelta = signedDelta
                            lastAnnounceTime = now
                            politeAnnouncement = if (state.hasCompassSensor) {
                                guidanceText
                            } else {
                                context.getString(R.string.qibla_bearing_cd, bearingStr)
                            }
                        }
                    }

                    // Prominent numeric bearing card (essential for accessibility + sensorless fallback)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAligned) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.qibla_bearing_label, bearingStr),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            if (state.hasCompassSensor) {
                                Text(
                                    text = stringResource(R.string.qibla_heading_label, headingStr),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Text(
                                text = stringResource(R.string.qibla_distance_label, distanceStr),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(
                                onClick = { showCityPicker = true },
                                modifier = Modifier.defaultMinSize(minHeight = minTouch)
                            ) {
                                Icon(Icons.Outlined.LocationCity, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(loc.locationLabel)
                            }
                        }
                    }

                    // Custom Canvas Compass
                    QiblaCompass(
                        qiblaBearingDegrees = loc.bearingDegrees,
                        deviceHeadingDegrees = state.deviceHeadingDegrees,
                        hasCompassSensor = state.hasCompassSensor,
                        guidanceText = guidanceText,
                        isAligned = isAligned,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Live directional guidance banner (LiveRegionMode.Polite, >5° throttled)
                    Surface(
                        color = if (isAligned) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isAligned) {
                                    Icons.Outlined.CheckCircle
                                } else {
                                    Icons.Outlined.Explore
                                },
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = politeAnnouncement,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Accuracy status or sensor-unavailable fallback notice
                    if (!state.hasCompassSensor) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.qibla_no_sensor_notice),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    } else {
                        val accuracyText = when (state.accuracyLevel) {
                            SensorAccuracyLevel.HIGH -> stringResource(R.string.qibla_accuracy_high)
                            SensorAccuracyLevel.MEDIUM -> stringResource(R.string.qibla_accuracy_medium)
                            SensorAccuracyLevel.LOW,
                            SensorAccuracyLevel.UNAVAILABLE -> stringResource(R.string.qibla_accuracy_low)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = accuracyText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.accuracyLevel == SensorAccuracyLevel.LOW) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.qibla_calibration_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCityId = state.selectedFallbackCityId,
            onSelectCity = { city ->
                showCityPicker = false
                viewModel.selectFallbackCity(city)
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

private fun getDisplayRotation(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull() ?: Surface.ROTATION_0
    } else {
        @Suppress("DEPRECATION")
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }
}

