package com.r0madeus.diminity.ui

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.r0madeus.diminity.DimOverlayService
import com.r0madeus.diminity.DiminityQuickSettingsTile
import com.r0madeus.diminity.R
import com.r0madeus.diminity.data.AppThemeMode
import com.r0madeus.diminity.data.DimSettings
import com.r0madeus.diminity.ui.theme.DiminityColors
import com.r0madeus.diminity.ui.theme.DiminityTheme
import kotlin.math.roundToInt

private val RadiusXs = 2.dp
private val RadiusSm = 4.dp
private const val MotionDurationMs = 140

private data class PresetItem(
    val nameResId: Int,
    val dimLevel: Float,
    val blueFilterLevel: Float,
    val label: String,
)

@Composable
fun DiminitySettingsScreen(
    modifier: Modifier = Modifier,
    settingsState: DimSettings? = null,
    isServiceRunning: Boolean = false,
    currentThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    notificationPermissionMessage: String? = null,
    tileAddStatusMessage: String? = null,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onDimLevelFinished: (Float) -> Unit = {},
    onBlueFilterLevelFinished: (Float) -> Unit = {},
    onPresetSelected: (Float, Float) -> Unit = { _, _ -> },
    onNotificationPermissionMessageChange: (String?) -> Unit = {},
    onTileAddStatusMessageChange: (String?) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = DiminityColors.current

    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var isBatteryOptimizationIgnored by remember {
        mutableStateOf(
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        )
    }

    var hasOverlayPermission by remember {
        mutableStateOf(
            try {
                Settings.canDrawOverlays(context)
            } catch (_: Exception) {
                false
            }
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var hasRequestedNotificationThisSession by rememberSaveable { mutableStateOf(false) }

    var dimLevel by remember { mutableFloatStateOf(0.35f) }
    var blueFilterLevel by remember { mutableFloatStateOf(0.0f) }

    val versionName = remember(context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    LaunchedEffect(settingsState) {
        settingsState?.let { settings ->
            dimLevel = settings.dimLevel
            blueFilterLevel = settings.blueFilterLevel
        }
    }

    val notificationPermissionWarningString = stringResource(R.string.notification_permission_warning)

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            onNotificationPermissionMessageChange(null)
        } else {
            onNotificationPermissionMessageChange(notificationPermissionWarningString)
        }
        if (hasOverlayPermission) {
            startDimOverlayService(context, dimLevel, blueFilterLevel)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = try {
                    Settings.canDrawOverlays(context)
                } catch (_: Exception) {
                    false
                }
                hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                if (hasNotificationPermission) {
                    onNotificationPermissionMessageChange(null)
                }
                isBatteryOptimizationIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val onRequestIgnoreBatteryOptimization = {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${context.packageName}".toUri(),
                )
                context.startActivity(fallbackIntent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val onToggleDimming = {
        if (isServiceRunning) {
            stopDimOverlayService(context)
        } else {
            if (!hasOverlayPermission) {
                try {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        "package:${context.packageName}".toUri(),
                    )
                    context.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else if (
                !hasNotificationPermission &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasRequestedNotificationThisSession
            ) {
                hasRequestedNotificationThisSession = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onNotificationPermissionMessageChange(
                    if (hasNotificationPermission) null else notificationPermissionWarningString
                )
                startDimOverlayService(context, dimLevel, blueFilterLevel)
            }
        }
    }

    val onOpenGitHub = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, "https://github.com/r0madeus/diminity".toUri())
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = tokens.canvas,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeaderSection(
                isServiceRunning = isServiceRunning,
                onOpenGitHub = onOpenGitHub,
            )

            ExtraDimSwitchCard(
                isServiceRunning = isServiceRunning,
                hasOverlayPermission = hasOverlayPermission,
                onToggleDimming = onToggleDimming,
            )

            PresetsCard(
                currentDimLevel = dimLevel,
                currentBlueFilterLevel = blueFilterLevel,
                onSelectPreset = { newDim, newBlue ->
                    dimLevel = newDim
                    blueFilterLevel = newBlue
                    onPresetSelected(newDim, newBlue)
                    if (isServiceRunning) {
                        updateDimOverlayService(context, newDim, newBlue)
                    }
                },
            )

            LevelSliderCard(
                title = stringResource(R.string.dim_level_title),
                value = dimLevel,
                valueRange = 0f..0.80f,
                onValueChange = { newLevel ->
                    dimLevel = newLevel
                    if (isServiceRunning) {
                        updateDimOverlayService(context, newLevel, blueFilterLevel)
                    }
                },
                onValueChangeFinished = {
                    onDimLevelFinished(dimLevel)
                },
            )

            LevelSliderCard(
                title = stringResource(R.string.blue_filter_title),
                value = blueFilterLevel,
                valueRange = 0f..1.00f,
                onValueChange = { newLevel ->
                    blueFilterLevel = newLevel
                    if (isServiceRunning) {
                        updateDimOverlayService(context, dimLevel, newLevel)
                    }
                },
                onValueChangeFinished = {
                    onBlueFilterLevelFinished(blueFilterLevel)
                },
            )

            if (notificationPermissionMessage != null) {
                NotificationPermissionWarningCard(message = notificationPermissionMessage)
            }

            ThemeModeCard(
                currentThemeMode = currentThemeMode,
                onThemeModeChange = onThemeModeChange,
            )

            if (!isBatteryOptimizationIgnored) {
                BatteryOptimizationCard(onRequestIgnore = onRequestIgnoreBatteryOptimization)
            }

            QuickSettingsTileCard(
                onRequestAddTile = {
                    requestAddQuickSettingsTile(context) { message ->
                        onTileAddStatusMessageChange(message)
                    }
                },
                statusMessage = tileAddStatusMessage,
            )

            OverlayPermissionInfoCard()

            FooterSection(versionName = versionName)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun requestAddQuickSettingsTile(
    context: Context,
    onResult: (String) -> Unit,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager == null) {
            onResult(context.getString(R.string.qs_status_unsupported))
            return
        }

        val componentName = ComponentName(context, DiminityQuickSettingsTile::class.java)
        val executor = ContextCompat.getMainExecutor(context)
        val tileIcon = AndroidIcon.createWithResource(context, R.drawable.ic_stat_diminity)

        try {
            statusBarManager.requestAddTileService(
                componentName,
                context.getString(R.string.app_name),
                tileIcon,
                executor,
            ) { resultCode ->
                when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                        onResult(context.getString(R.string.qs_status_added))
                    }
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                        onResult(context.getString(R.string.qs_status_already_added))
                    }
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> {
                        onResult(context.getString(R.string.qs_status_not_added))
                    }
                    else -> {
                        onResult(context.getString(R.string.qs_status_error))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(context.getString(R.string.qs_status_error))
        }
    } else {
        onResult(context.getString(R.string.qs_status_requires_android13))
    }
}

private fun startDimOverlayService(context: Context, dimLevel: Float, blueFilterLevel: Float) {
    val intent = Intent(context, DimOverlayService::class.java).apply {
        action = DimOverlayService.ACTION_START
        putExtra(DimOverlayService.EXTRA_DIM_LEVEL, dimLevel)
        putExtra(DimOverlayService.EXTRA_BLUE_FILTER_LEVEL, blueFilterLevel)
    }
    context.startForegroundService(intent)
}

private fun stopDimOverlayService(context: Context) {
    val intent = Intent(context, DimOverlayService::class.java).apply {
        action = DimOverlayService.ACTION_STOP
    }
    context.startService(intent)
}

private fun updateDimOverlayService(context: Context, dimLevel: Float, blueFilterLevel: Float) {
    val intent = Intent(context, DimOverlayService::class.java).apply {
        action = DimOverlayService.ACTION_UPDATE
        putExtra(DimOverlayService.EXTRA_DIM_LEVEL, dimLevel)
        putExtra(DimOverlayService.EXTRA_BLUE_FILTER_LEVEL, blueFilterLevel)
    }
    context.startService(intent)
}

@Composable
private fun HeaderSection(
    isServiceRunning: Boolean,
    onOpenGitHub: () -> Unit,
) {
    val tokens = DiminityColors.current
    val dotColor by animateColorAsState(
        targetValue = if (isServiceRunning) tokens.signalRec else tokens.inkMuted,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "rec_dot_color",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(RadiusSm))
                    .background(tokens.surface)
                    .border(1.dp, tokens.border, RoundedCornerShape(RadiusSm)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(32.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }

        IconButton(
            onClick = onOpenGitHub,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(RadiusXs))
                .border(1.dp, tokens.border, RoundedCornerShape(RadiusXs)),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_github),
                contentDescription = stringResource(R.string.open_github_repository),
                tint = tokens.inkSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ExtraDimSwitchCard(
    isServiceRunning: Boolean,
    hasOverlayPermission: Boolean,
    onToggleDimming: () -> Unit,
) {
    val tokens = DiminityColors.current
    val statusText = when {
        isServiceRunning -> stringResource(R.string.status_active)
        !hasOverlayPermission -> stringResource(R.string.status_permission_required)
        else -> stringResource(R.string.status_permission_granted)
    }

    val containerColor by animateColorAsState(
        targetValue = if (isServiceRunning) tokens.elevated else tokens.surface,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "switch_card_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isServiceRunning) tokens.borderStrong else tokens.border,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "switch_card_border",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusSm))
            .toggleable(
                value = isServiceRunning,
                role = Role.Switch,
                onValueChange = { onToggleDimming() },
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.extra_dim_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isServiceRunning -> tokens.signalRec
                                    !hasOverlayPermission -> tokens.statusWarn
                                    else -> tokens.inkMuted
                                }
                            ),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isServiceRunning) tokens.inkPrimary else tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            MonochromeToggle(checked = isServiceRunning)
        }
    }
}

@Composable
private fun MonochromeToggle(checked: Boolean) {
    val tokens = DiminityColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) tokens.accentPrimary else tokens.canvas,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "toggle_track",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) tokens.onAccentPrimary else tokens.inkSecondary,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "toggle_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = MotionDurationMs, easing = FastOutSlowInEasing),
        label = "toggle_offset",
    )

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(RadiusXs))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) tokens.accentPrimary else tokens.borderStrong,
                shape = RoundedCornerShape(RadiusXs),
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(RoundedCornerShape(RadiusXs))
                .background(thumbColor),
        )
    }
}

@Composable
private fun PresetsCard(
    currentDimLevel: Float,
    currentBlueFilterLevel: Float,
    onSelectPreset: (dim: Float, blueFilter: Float) -> Unit,
) {
    val tokens = DiminityColors.current
    val presets = remember {
        listOf(
            PresetItem(R.string.preset_balanced, 0.35f, 0.35f, "%35 • %35"),
            PresetItem(R.string.preset_night_reading, 0.55f, 0.65f, "%55 • %65"),
            PresetItem(R.string.preset_sleep, 0.75f, 0.85f, "%75 • %85"),
            PresetItem(R.string.preset_reset, 0.00f, 0.00f, "%0 • %0"),
        )
    }

    val currentDimPercent = (currentDimLevel * 100).roundToInt()
    val currentBluePercent = (currentBlueFilterLevel * 100).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tokens.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.presets_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val p1 = presets[0]
                    PresetButton(
                        modifier = Modifier.weight(1f),
                        item = p1,
                        isSelected = currentDimPercent == 35 && currentBluePercent == 35,
                        onClick = { onSelectPreset(p1.dimLevel, p1.blueFilterLevel) },
                    )

                    val p2 = presets[1]
                    PresetButton(
                        modifier = Modifier.weight(1f),
                        item = p2,
                        isSelected = currentDimPercent == 55 && currentBluePercent == 65,
                        onClick = { onSelectPreset(p2.dimLevel, p2.blueFilterLevel) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val p3 = presets[2]
                    PresetButton(
                        modifier = Modifier.weight(1f),
                        item = p3,
                        isSelected = currentDimPercent == 75 && currentBluePercent == 85,
                        onClick = { onSelectPreset(p3.dimLevel, p3.blueFilterLevel) },
                    )

                    val p4 = presets[3]
                    PresetButton(
                        modifier = Modifier.weight(1f),
                        item = p4,
                        isSelected = currentDimPercent == 0 && currentBluePercent == 0,
                        onClick = { onSelectPreset(p4.dimLevel, p4.blueFilterLevel) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetButton(
    modifier: Modifier = Modifier,
    item: PresetItem,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = DiminityColors.current
    val containerColor = if (isSelected) tokens.elevated else tokens.canvas
    val borderColor = if (isSelected) tokens.borderStrong else tokens.border
    val titleColor = if (isSelected) tokens.inkPrimary else tokens.inkSecondary
    val metaColor = if (isSelected) tokens.inkSecondary else tokens.inkMuted

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusXs))
            .clickable { onClick() },
        shape = RoundedCornerShape(RadiusXs),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(item.nameResId),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                color = metaColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LevelSliderCard(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val tokens = DiminityColors.current
    val percentageText = "%${(value * 100).roundToInt()}"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tokens.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(RadiusXs),
                    color = tokens.elevated,
                    border = BorderStroke(1.dp, tokens.border),
                ) {
                    Text(
                        text = percentageText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.inkPrimary,
                        maxLines = 1,
                    )
                }
            }

            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                modifier = Modifier.semantics {
                    contentDescription = "$title $percentageText"
                },
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accentPrimary,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = tokens.border,
                ),
            )
        }
    }
}

@Composable
private fun ThemeModeCard(
    currentThemeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
) {
    val tokens = DiminityColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tokens.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.theme_mode_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeOptionButton(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.theme_system),
                    isSelected = currentThemeMode == AppThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(AppThemeMode.SYSTEM) },
                )
                ThemeOptionButton(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.theme_light),
                    isSelected = currentThemeMode == AppThemeMode.LIGHT,
                    onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                )
                ThemeOptionButton(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.theme_dark),
                    isSelected = currentThemeMode == AppThemeMode.DARK,
                    onClick = { onThemeModeChange(AppThemeMode.DARK) },
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionButton(
    modifier: Modifier = Modifier,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = DiminityColors.current
    val containerColor = if (isSelected) tokens.elevated else tokens.canvas
    val contentColor = if (isSelected) tokens.inkPrimary else tokens.inkSecondary
    val borderColor = if (isSelected) tokens.borderStrong else tokens.border

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusXs))
            .clickable { onClick() },
        shape = RoundedCornerShape(RadiusXs),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryOptimizationCard(
    onRequestIgnore: () -> Unit,
) {
    val tokens = DiminityColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusSm))
            .clickable { onRequestIgnore() },
        colors = CardDefaults.cardColors(containerColor = tokens.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.background_protection_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.background_protection_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotificationPermissionWarningCard(message: String) {
    val tokens = DiminityColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tokens.elevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.signalRec),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InfoIcon(
                modifier = Modifier.size(18.dp),
                tint = tokens.signalRec,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickSettingsTileCard(
    onRequestAddTile: () -> Unit,
    statusMessage: String?,
) {
    val tokens = DiminityColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusSm))
            .clickable { onRequestAddTile() },
        colors = CardDefaults.cardColors(containerColor = tokens.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.quick_settings_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = statusMessage ?: stringResource(R.string.quick_settings_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = if (statusMessage != null) tokens.inkPrimary else tokens.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OverlayPermissionInfoCard() {
    val tokens = DiminityColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tokens.canvas),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, tokens.border),
        shape = RoundedCornerShape(RadiusSm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            InfoIcon(
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 2.dp),
                tint = tokens.inkSecondary,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = stringResource(R.string.overlay_permission_info),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FooterSection(versionName: String) {
    val tokens = DiminityColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.app_footer_info, versionName),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoIcon(
    modifier: Modifier = Modifier,
    tint: Color,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = tint,
            radius = radius * 0.9f,
            center = center,
            style = Stroke(width = radius * 0.18f),
        )

        drawCircle(
            color = tint,
            radius = radius * 0.12f,
            center = Offset(center.x, center.y - radius * 0.38f),
        )

        drawLine(
            color = tint,
            start = Offset(center.x, center.y - radius * 0.08f),
            end = Offset(center.x, center.y + radius * 0.45f),
            strokeWidth = radius * 0.22f,
            cap = StrokeCap.Round,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DiminitySettingsScreenDarkPreview() {
    DiminityTheme(themeMode = AppThemeMode.DARK) {
        DiminitySettingsScreen(isServiceRunning = true)
    }
}

@Preview(showBackground = true)
@Composable
fun DiminitySettingsScreenLightPreview() {
    DiminityTheme(themeMode = AppThemeMode.LIGHT) {
        DiminitySettingsScreen(isServiceRunning = false)
    }
}
