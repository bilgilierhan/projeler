package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.HaberAITheme
import com.example.ui.viewmodel.HaberViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HaberAIApp()
        }
    }
}

@Composable
fun HaberAIApp(viewModel: HaberViewModel = viewModel()) {
    val isSeedReady by viewModel.isSeedReady.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val darkThemeOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()

    val isDark = darkThemeOverride ?: isSystemInDarkTheme()

    HaberAITheme(darkTheme = isDark) {
        Surface(modifier = Modifier.fillMaxSize()) {
            when {
                !isSeedReady || isLoggedIn == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                isLoggedIn == false || currentUser == null -> {
                    AuthScreen(
                        authUiState = authUiState,
                        onSignIn = viewModel::signIn,
                        onRegister = viewModel::register,
                        onClearError = viewModel::clearAuthError
                    )
                }
                else -> {
                    MainAppShell(
                        viewModel = viewModel,
                        darkThemeOverride = darkThemeOverride
                    )
                }
            }
        }
    }
}
