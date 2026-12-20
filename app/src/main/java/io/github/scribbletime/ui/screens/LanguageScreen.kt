package io.github.scribbletime.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.BrandFont
import io.github.scribbletime.ui.theme.paper
import io.github.scribbletime.ui.Languages
import java.util.Locale

/**
 * Shown once, on first launch. The welcome text is in the phone's language when we have it;
 * every language name is in its own language.
 */
@Composable
fun LanguageScreen(onChosen: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(Languages.suggested()) }
    // Preview the texts in the ticked language; Continue then makes it the app language.
    InLanguage(selected) {
    Surface(Modifier.fillMaxSize().paper(), color = Color.Transparent) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, fontFamily = BrandFont)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.welcome_text), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.choose_language), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LanguageOptions(selected, onSelect = { tag -> if (tag != null) selected = tag })
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onChosen(selected) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.continue_button))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.language_later),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    }
}

/** Shows [content] with string resources in the language [tag], without changing the app language. */
@Composable
private fun InLanguage(tag: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localized = remember(tag, configuration) {
        Configuration(configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
    }
    val localizedContext = remember(localized, context) { context.createConfigurationContext(localized) }
    CompositionLocalProvider(
        LocalConfiguration provides localized,
        LocalContext provides localizedContext,
        content = content,
    )
}

/** Radio list of the shipped languages; [selected] null means "phone language" (settings only). */
@Composable
fun LanguageOptions(selected: String?, onSelect: (String?) -> Unit, includeSystem: Boolean = false) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (includeSystem) {
            LanguageRow(stringResource(R.string.language_system), selected == null) { onSelect(null) }
        }
        Languages.all.forEach { lang ->
            LanguageRow(lang.name, selected == lang.tag) { onSelect(lang.tag) }
        }
    }
}

@Composable
private fun LanguageRow(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .selectable(selected = checked, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = checked, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}
