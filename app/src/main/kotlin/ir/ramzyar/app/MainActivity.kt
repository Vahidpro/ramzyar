package ir.ramzyar.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.ui.navigation.RamzyarNavHost
import ir.ramzyar.app.ui.security.BiometricLockScreen
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.designsystem.theme.RamzyarTheme
import ir.ramzyar.core.model.ThemeMode
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsState by settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = null
            )
            var isUnlocked by rememberSaveable { mutableStateOf(false) }

            val currentBiometricEnabled by rememberUpdatedState(
                settingsState?.biometricLockEnabled == true
            )

            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (currentBiometricEnabled && !isChangingConfigurations) {
                    isUnlocked = false
                }
            }

            val settings = settingsState
            if (settings == null) {
                RamzyarTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
                return@setContent
            }

            LaunchedEffect(settings.biometricLockEnabled) {
                if (!settings.biometricLockEnabled) {
                    isUnlocked = true
                }
            }

            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            RamzyarTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColorEnabled,
                language = settings.language
            ) {
                if (settings.biometricLockEnabled && !isUnlocked) {
                    val strings = remember(settings.language) {
                        AppStrings.forLanguage(settings.language)
                    }
                    BiometricLockScreen(
                        strings = strings,
                        onUnlocked = { isUnlocked = true }
                    )
                } else {
                    RamzyarNavHost()
                }
            }
        }
    }
}
