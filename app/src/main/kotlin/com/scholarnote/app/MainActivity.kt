package com.scholarnote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.designsystem.theme.ScholarNoteTheme
import com.scholarnote.core.model.UserPreferences
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            mainViewModel.uiState.value is MainUiState.Loading
        }

        enableEdgeToEdge()

        setContent {
            val state by mainViewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val systemIsDark = isSystemInDarkTheme()

            val preferences = when (val current = state) {
                is MainUiState.Ready -> current.preferences
                MainUiState.Loading -> UserPreferences()
            }

            ScholarNoteTheme(
                themeMode = preferences.themeMode,
                accentPreset = preferences.accentPreset,
                systemIsDark = systemIsDark
            ) {
                ScholarNoteApp(
                    onboardingCompleted = preferences.onboardingCompleted,
                    useNavigationRail = useNavigationRail
                )
            }
        }
    }
}
