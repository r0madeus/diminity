package com.r0madeus.diminity

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.r0madeus.diminity.data.AppThemeMode
import com.r0madeus.diminity.ui.DiminitySettingsScreen
import com.r0madeus.diminity.ui.theme.DiminityTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DimViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
            val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
            val notificationPermissionMessage by viewModel.notificationPermissionMessage.collectAsStateWithLifecycle()
            val tileAddStatusMessage by viewModel.tileAddStatusMessage.collectAsStateWithLifecycle()
            val themeMode = settingsState?.themeMode ?: AppThemeMode.SYSTEM

            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            DiminityTheme(themeMode = themeMode) {
                DiminitySettingsScreen(
                    settingsState = settingsState,
                    isServiceRunning = isServiceRunning,
                    currentThemeMode = themeMode,
                    notificationPermissionMessage = notificationPermissionMessage,
                    tileAddStatusMessage = tileAddStatusMessage,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDimLevelFinished = viewModel::setDimLevel,
                    onBlueFilterLevelFinished = viewModel::setBlueFilterLevel,
                    onPresetSelected = viewModel::setSettings,
                    onNotificationPermissionMessageChange = viewModel::setNotificationPermissionMessage,
                    onTileAddStatusMessageChange = viewModel::setTileAddStatusMessage,
                )
            }
        }
    }
}
