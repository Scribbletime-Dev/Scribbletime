package io.github.scribbletime.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.BrandFont
import io.github.scribbletime.ui.theme.paper

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    // Ask straight away; the button is for when the prompt was dismissed.
    LaunchedEffect(Unit) { onUnlock() }
    Surface(Modifier.fillMaxSize().paper(), color = Color.Transparent) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontFamily = BrandFont)
            Text(stringResource(R.string.locked_text), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onUnlock) { Text(stringResource(R.string.unlock)) }
        }
    }
}
