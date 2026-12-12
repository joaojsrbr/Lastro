package com.lastro.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import com.lastro.app.ui.OnboardingScreen
import com.lastro.core.designsystem.theme.resolveDark
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.app.ui.LastroApp
import com.lastro.app.ui.LockScreen
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroTheme
import dagger.hilt.android.AndroidEntryPoint

private enum class AppScreen { ONBOARDING, LOCKED, APP }

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ui by viewModel.uiState.collectAsStateWithLifecycle()
            val unlocked by viewModel.unlocked.collectAsStateWithLifecycle()
            when (val s = ui) {
                MainUiState.Loading -> Box(Modifier.fillMaxSize().background(if (isSystemInDarkTheme()) Color(0xFF0A0C11) else Color(0xFFF4F5F9)))
                is MainUiState.Ready -> {
                    val dark = resolveDark(s.settings.themeMode)
                    // Ícones da barra de status/navegação acompanham o tema.
                    DisposableEffect(dark) {
                        enableEdgeToEdge(
                            statusBarStyle = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                            navigationBarStyle = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        )
                        onDispose {}
                    }
                    LastroTheme(darkTheme = dark, accent = s.settings.accent, hideValues = s.settings.hideValues) {
                        val screen = when {
                            !s.settings.onboardingDone -> AppScreen.ONBOARDING
                            s.settings.lockEnabled && !unlocked -> AppScreen.LOCKED
                            else -> AppScreen.APP
                        }
                        Box(Modifier.fillMaxSize().background(LastroColors.Background)) {
                            AnimatedContent(
                                targetState = screen,
                                transitionSpec = { (fadeIn(tween(450)) + scaleIn(tween(450), initialScale = 0.94f)) togetherWith fadeOut(tween(250)) },
                                label = "appScreen",
                            ) { target ->
                                when (target) {
                                    AppScreen.ONBOARDING -> OnboardingScreen(
                                        themeMode = s.settings.themeMode,
                                        accent = s.settings.accent,
                                        onThemeMode = viewModel::setThemeMode,
                                        onAccent = viewModel::setAccent,
                                        onFinish = viewModel::finishOnboarding,
                                    )
                                    AppScreen.LOCKED -> LockScreen(onUnlock = ::authenticate)
                                    AppScreen.APP -> LastroApp()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) viewModel.onBackground()
    }

    private fun authenticate() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.onUnlocked()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear Lastro")
            .setSubtitle("Use sua digital, rosto ou PIN")
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }
}
