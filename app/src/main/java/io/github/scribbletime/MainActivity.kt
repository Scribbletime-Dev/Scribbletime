package io.github.scribbletime

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.scribbletime.data.ThemeMode
import io.github.scribbletime.system.Reminders
import io.github.scribbletime.ui.ScribbletimeNav
import io.github.scribbletime.ui.Languages
import io.github.scribbletime.ui.screens.LanguageScreen
import io.github.scribbletime.ui.screens.LockScreen
import io.github.scribbletime.ui.theme.ScribbletimeTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

// AppCompatActivity: needed for the per-app language on Android 8–12, and it is the
// FragmentActivity that BiometricPrompt needs.
class MainActivity : AppCompatActivity() {

    /** A screen to open, from a notification or the widget: "day/<date>" or "note/<date>/0". */
    private val openRoute = MutableStateFlow<String?>(null)

    private var locked by mutableStateOf(true)
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ScribbletimeApp
        locked = savedInstanceState?.getBoolean(KEY_LOCKED, true) ?: true
        handleIntent(intent)

        // Hide diary contents from the recent-apps screen and screenshots when the lock is on.
        lifecycleScope.launch {
            app.settings.state.collect { s ->
                if (s.lock) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }

        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            ScribbletimeTheme(
                darkTheme = dark,
                dynamicColor = settings.dynamicColor,
                font = settings.font,
                textSize = settings.textSize,
            ) {
                when {
                    !settings.languageChosen -> LanguageScreen(onChosen = { tag ->
                        app.settings.update { it.copy(languageChosen = true) }
                        app.translateDefaultTags(tag)
                        Languages.set(tag)
                    })
                    settings.lock && locked -> LockScreen(onUnlock = ::authenticate)
                    else -> ScribbletimeNav(openRoute = openRoute)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        // Lock again after 30 s in the background (short trips to a file or photo picker don't count).
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > LOCK_AFTER_MS) locked = true
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LOCKED, locked)
    }

    private fun handleIntent(intent: Intent?) {
        val date = intent?.getStringExtra(EXTRA_OPEN_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return
        if (intent.getBooleanExtra(EXTRA_NEW_NOTE, false)) {
            Reminders.cancel(this) // "Write note" in the reminder
            openRoute.value = "note/$date/0"
        } else {
            openRoute.value = "day/$date"
        }
    }

    private fun authenticate() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    locked = false
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.unlock_title))
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }

    companion object {
        private const val KEY_LOCKED = "locked"
        private const val EXTRA_OPEN_DATE = "open_date"
        private const val EXTRA_NEW_NOTE = "new_note"
        private const val LOCK_AFTER_MS = 30_000L

        /** Fingerprint/face, or the phone's own PIN, pattern or password. */
        const val AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

        fun canLock(context: Context): Boolean =
            BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

        /** Opens a new note for right now. */
        fun newNoteIntent(context: Context): Intent =
            openDayIntent(context, LocalDate.now()).putExtra(EXTRA_NEW_NOTE, true)

        fun openDayIntent(context: Context, date: LocalDate): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_DATE, date.toString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
