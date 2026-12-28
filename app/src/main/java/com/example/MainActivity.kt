package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ThemePreference
import com.example.ui.ApexRoofApp
import com.example.ui.theme.ApexRoofTheme
import com.example.ui.viewmodel.ApexRoofViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ApexRoofViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            ApexRoofTheme(darkTheme = darkTheme) {
                ApexRoofApp(viewModel = viewModel)
            }
        }
    }
}
