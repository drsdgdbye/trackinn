package pro.drsdgdbye.trackinn

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import pro.drsdgdbye.trackinn.domain.settings.model.ThemeMode
import pro.drsdgdbye.trackinn.ui.settings.RootViewModel
import pro.drsdgdbye.trackinn.ui.theme.TrackinnTheme

/**
 * Локализованный контекст, который при этом остаётся ActivityResultRegistryOwner,
 * чтобы rememberLauncherForActivityResult продолжал работать.
 */
private class LocalizedContext(
    base: Context,
    private val registry: ActivityResultRegistry
) : ContextWrapper(base), ActivityResultRegistryOwner {
    override val activityResultRegistry: ActivityResultRegistry
        get() = registry
}

class MainActivity : AppCompatActivity() {
    private var sharedTaskText by mutableStateOf<String?>(null)

    private fun receiveSharedText(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { sharedTaskText = it }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveSharedText(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("sharedTaskText", sharedTaskText)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) receiveSharedText(intent)
        else sharedTaskText = savedInstanceState.getString("sharedTaskText")

        // Применяем сохранённую локаль для системных API (Locale.getDefault, форматы дат)
        val rootViewModel = androidx.lifecycle.ViewModelProvider(this, RootViewModel.Factory)[RootViewModel::class.java]
        val initialSettings = runBlocking { rootViewModel.settings.first() }
        val lang = initialSettings.language
        val localeList = if (lang != null) LocaleListCompat.forLanguageTags(lang) else LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(localeList)

        enableEdgeToEdge()
        setContent {
            val settings by rootViewModel.settings.collectAsState(initial = initialSettings)
            val themeMode = settings.theme
            val language = settings.language
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            androidx.compose.runtime.SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            // Локализованный контекст: язык меняется мгновенно и без пересоздания
            // активности (без бликов), просто пересобирая композицию.
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            val registry = LocalActivityResultRegistryOwner.current?.activityResultRegistry
            val localizedContext = remember(context, language, configuration, registry) {
                if (language == null) context
                else {
                    val newConfig = Configuration(configuration)
                    newConfig.setLocales(android.os.LocaleList(Locale.forLanguageTag(language)))
                    LocalizedContext(
                        context.createConfigurationContext(newConfig),
                        registry ?: (context as? ActivityResultRegistryOwner)?.activityResultRegistry ?: (this@MainActivity).activityResultRegistry
                    )
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
                TrackinnTheme(darkTheme = darkTheme, colorTheme = settings.colorTheme) {
                    TrackinnRoot(settings, sharedTaskText) { sharedTaskText = null }
                }
            }
        }
    }
}
