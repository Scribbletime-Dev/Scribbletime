package io.github.scribbletime.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.scribbletime.R
import io.github.scribbletime.ui.Mood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** One horizontal bar split by how often each mood occurs. */
@Composable
fun MoodDistributionBar(distribution: List<Int>, modifier: Modifier = Modifier) {
    val total = distribution.sum()
    Row(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (total > 0) {
            Mood.values().forEachIndexed { i, m ->
                val n = distribution[i]
                if (n > 0) Box(Modifier.weight(n.toFloat()).height(12.dp).background(m.color))
            }
        }
    }
}

fun formatMood(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

/** Short excerpt around the first match of [query], with every match highlighted. */
fun highlightedSnippet(text: String, query: String, highlight: Color, maxChars: Int = 220): AnnotatedString {
    val q = query.trim()
    val lower = text.lowercase()
    val qLower = q.lowercase()
    // Lowercasing can change string length for a few characters; skip highlighting then.
    if (q.isEmpty() || lower.length != text.length) return AnnotatedString(text.take(maxChars))

    val first = lower.indexOf(qLower)
    val start = if (first > 60) first - 40 else 0
    val end = minOf(text.length, start + maxChars)
    val prefix = if (start > 0) "…" else ""

    return buildAnnotatedString {
        append(prefix)
        var i = start
        while (i < end) {
            val j = lower.indexOf(qLower, i)
            if (j < 0 || j >= end) {
                append(text.substring(i, end))
                break
            }
            append(text.substring(i, j))
            val matchEnd = minOf(j + q.length, end)
            withStyle(SpanStyle(background = highlight, fontWeight = FontWeight.SemiBold)) {
                append(text.substring(j, matchEnd))
            }
            i = matchEnd
        }
    }
}

/** Loads [file] off the main thread, scaled down to roughly [maxPx] on its longest side. */
@Composable
fun PhotoImage(
    file: File,
    maxPx: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file, maxPx) {
        value = withContext(Dispatchers.IO) { decodeSampled(file, maxPx)?.asImageBitmap() }
    }
    val image = bitmap
    if (image != null) {
        Image(image, contentDescription = null, modifier = modifier, contentScale = contentScale)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

private fun decodeSampled(file: File, maxPx: Int): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
