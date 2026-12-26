package io.github.scribbletime.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.scribbletime.ui.theme.fontFor
import io.github.scribbletime.data.TextSize
import io.github.scribbletime.data.FontChoice
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.MainActivity
import io.github.scribbletime.R
import io.github.scribbletime.ScribbletimeApp
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.data.ThemeMode
import io.github.scribbletime.system.Reminders
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Languages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: DiaryViewModel, onManageTags: () -> Unit, onHiddenWords: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var pickLanguage by remember { mutableStateOf(false) }
    val languageName = Languages.current()?.let { tag -> Languages.all.firstOrNull { it.tag == tag }?.name }
        ?: stringResource(R.string.language_system)

    /** Runs [block] and shows its message, or the error, in a snackbar. */
    fun launchAndReport(block: suspend () -> String) {
        scope.launch {
            val message = runCatching { block() }.getOrElse {
                context.getString(R.string.action_failed, it.message ?: it.javaClass.simpleName)
            }
            snackbar.showSnackbar(message)
        }
    }

    fun writeTo(uri: Uri?, block: suspend (OutputStream) -> Unit, done: Int) {
        if (uri == null) return
        launchAndReport {
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { block(it) } ?: error("could not open file")
            }
            context.getString(done)
        }
    }

    fun readFrom(uri: Uri?, block: suspend (InputStream) -> String) {
        if (uri == null) return
        launchAndReport {
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { block(it) } ?: error("could not open file")
            }
        }
    }

    val exportZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) {
        writeTo(it, vm::exportZip, R.string.exported)
    }
    val exportPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
        writeTo(it, vm::exportPdf, R.string.exported)
    }
    val exportMd = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) {
        writeTo(it, vm::exportMarkdown, R.string.exported)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        readFrom(uri) { context.getString(R.string.imported_n, vm.importBackup(it)) }
    }
    val importDaylio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        readFrom(uri) {
            val (imported, skipped) = vm.importDaylio(it)
            context.getString(R.string.daylio_imported, imported, skipped)
        }
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            vm.setBackupFolder(uri.toString())
            launchAndReport { context.getString(R.string.backup_written, vm.backupNow()) }
        }
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setReminder(granted)
        if (!granted) launchAndReport { context.getString(R.string.notifications_denied) }
    }

    fun pickReminderTime() {
        TimePickerDialog(
            context,
            { _, h, m -> vm.setReminder(true, h * 60 + m) },
            settings.reminderMinutes / 60,
            settings.reminderMinutes % 60,
            DateFormat.is24HourFormat(context),
        ).show()
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val reminderTime = LocalTime.of(settings.reminderMinutes / 60, settings.reminderMinutes % 60)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    val canLock = remember { MainActivity.canLock(context) }
    val today = LocalDate.now()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { VintageTopBar(title = { Text(stringResource(R.string.tab_settings)) }, showLogo = true) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Appearance
            SectionLabel(stringResource(R.string.appearance))
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.language)) },
                supportingContent = { Text(languageName) },
                leadingContent = { Icon(Icons.Filled.Language, null) },
                modifier = Modifier.clickable { pickLanguage = true },
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.theme)) },
                leadingContent = { Icon(Icons.Filled.Palette, null) },
                supportingContent = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.values().forEach { mode ->
                            FilterChip(
                                selected = settings.theme == mode,
                                onClick = { vm.setTheme(mode) },
                                label = { Text(stringResource(themeLabel(mode))) },
                            )
                        }
                    }
                },
            )
            // Font: each option is shown in its own lettering
            Text(
                stringResource(R.string.font),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            Column(Modifier.selectableGroup()) {
                FontChoice.values().forEach { f ->
                    val (family, fix) = fontFor(f)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = settings.font == f, onClick = { vm.setFont(f) }, role = Role.RadioButton)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = settings.font == f, onClick = null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(
                                stringResource(fontLabel(f)),
                                fontFamily = family,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp * fix,
                            )
                            Text(
                                stringResource(R.string.font_preview),
                                fontFamily = family,
                                fontSize = 15.sp * fix,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.text_size)) },
                supportingContent = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextSize.values().forEach { size ->
                            FilterChip(
                                selected = settings.textSize == size,
                                onClick = { vm.setTextSize(size) },
                                label = { Text(stringResource(sizeLabel(size))) },
                            )
                        }
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(
                    title = stringResource(R.string.dynamic_color),
                    subtitle = stringResource(R.string.dynamic_color_desc),
                    checked = settings.dynamicColor,
                    onChange = vm::setDynamicColor,
                )
            }
            HorizontalDivider()

            // Reminder
            SectionLabel(stringResource(R.string.reminder))
            SwitchRow(
                title = stringResource(R.string.daily_reminder),
                subtitle = stringResource(R.string.daily_reminder_desc),
                checked = settings.reminder,
                icon = { Icon(Icons.Filled.Notifications, null) },
                onChange = { on ->
                    if (on && !Reminders.canNotify(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setReminder(on)
                    }
                },
            )
            if (settings.reminder) {
                ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(stringResource(R.string.reminder_time)) },
                    supportingContent = { Text(reminderTime) },
                    modifier = Modifier.clickable { pickReminderTime() },
                )
            }
            HorizontalDivider()

            // Privacy
            SectionLabel(stringResource(R.string.privacy))
            SwitchRow(
                title = stringResource(R.string.app_lock),
                subtitle = stringResource(if (canLock) R.string.app_lock_desc else R.string.app_lock_unavailable),
                checked = settings.lock,
                enabled = canLock || settings.lock,
                icon = { Icon(Icons.Filled.Lock, null) },
                onChange = vm::setLock,
            )
            HorizontalDivider()

            // Tags
            SectionLabel(stringResource(R.string.tags))
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.manage_tags)) },
                supportingContent = { Text(settings.tags.joinToString(", "), maxLines = 2) },
                leadingContent = { Icon(Icons.AutoMirrored.Filled.Label, null) },
                modifier = Modifier.clickable(onClick = onManageTags),
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.hidden_words)) },
                supportingContent = {
                    Text(
                        settings.hiddenWords.sorted().joinToString(", ").ifEmpty { stringResource(R.string.hidden_words_empty) },
                        maxLines = 2,
                    )
                },
                leadingContent = { Icon(Icons.Filled.VisibilityOff, null) },
                modifier = Modifier.clickable(onClick = onHiddenWords),
            )
            HorizontalDivider()

            // Backup
            SectionLabel(stringResource(R.string.backup))
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.export_backup)) },
                supportingContent = { Text(stringResource(R.string.export_backup_desc)) },
                leadingContent = { Icon(Icons.Filled.FileUpload, null) },
                modifier = Modifier.clickable { exportZip.launch("scribbletime-backup-$today.zip") },
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.import_backup)) },
                supportingContent = { Text(stringResource(R.string.import_backup_desc)) },
                leadingContent = { Icon(Icons.Filled.FileDownload, null) },
                modifier = Modifier.clickable {
                    importBackup.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*"))
                },
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.backup_folder)) },
                supportingContent = {
                    Text(
                        settings.backupFolder?.let { Uri.parse(it).lastPathSegment?.substringAfterLast(':') }
                            ?: stringResource(R.string.backup_folder_desc),
                    )
                },
                leadingContent = { Icon(Icons.Filled.Folder, null) },
                modifier = Modifier.clickable { pickFolder.launch(null) },
            )
            if (settings.backupFolder != null) {
                SwitchRow(
                    title = stringResource(R.string.auto_backup),
                    subtitle = stringResource(R.string.auto_backup_desc),
                    checked = settings.autoBackup,
                    icon = { Icon(Icons.Filled.Backup, null) },
                    onChange = vm::setAutoBackup,
                )
                ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(stringResource(R.string.backup_now)) },
                    modifier = Modifier.clickable { launchAndReport { context.getString(R.string.backup_written, vm.backupNow()) } },
                )
            }
            HorizontalDivider()

            // Export
            SectionLabel(stringResource(R.string.export))
            if (filter.isActive) {
                Text(
                    stringResource(R.string.export_filtered_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.export_pdf)) },
                leadingContent = { Icon(Icons.Filled.PictureAsPdf, null) },
                modifier = Modifier.clickable { exportPdf.launch("scribbletime-$today.pdf") },
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.export_markdown)) },
                leadingContent = { Icon(Icons.Filled.Description, null) },
                modifier = Modifier.clickable { exportMd.launch("scribbletime-$today.md") },
            )
            HorizontalDivider()

            // Import from other apps
            SectionLabel(stringResource(R.string.import_other))
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.import_daylio)) },
                supportingContent = { Text(stringResource(R.string.import_daylio_desc)) },
                leadingContent = { Icon(Icons.Filled.TableChart, null) },
                modifier = Modifier.clickable {
                    importDaylio.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                },
            )
            HorizontalDivider()

            // Danger zone
            SectionLabel(stringResource(R.string.danger_zone))
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.delete_all), color = MaterialTheme.colorScheme.error) },
                leadingContent = { Icon(Icons.Filled.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                modifier = Modifier.clickable { confirmDelete = true },
            )
            HorizontalDivider()

            // About
            SectionLabel(stringResource(R.string.about))
            Text(
                stringResource(R.string.privacy_note),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Text(
                stringResource(R.string.version, version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    if (pickLanguage) {
        var choice by remember { mutableStateOf(Languages.current()) }
        AlertDialog(
            onDismissRequest = { pickLanguage = false },
            title = { Text(stringResource(R.string.language)) },
            text = { LanguageOptions(choice, onSelect = { choice = it }, includeSystem = true) },
            confirmButton = {
                TextButton(onClick = {
                    pickLanguage = false
                    (context.applicationContext as ScribbletimeApp).translateDefaultTags(choice)
                    Languages.set(choice)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickLanguage = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_all)) },
            text = { Text(stringResource(R.string.delete_all_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    launchAndReport {
                        vm.deleteAll()
                        context.getString(R.string.deleted_all)
                    }
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun fontLabel(f: FontChoice): Int = when (f) {
    FontChoice.CLEAR -> R.string.font_clear
    FontChoice.CLASSIC -> R.string.font_classic
    FontChoice.HANDWRITING -> R.string.font_handwriting
    FontChoice.TYPEWRITER -> R.string.font_typewriter
    FontChoice.MODERN -> R.string.font_modern
}

private fun sizeLabel(s: TextSize): Int = when (s) {
    TextSize.SMALL -> R.string.size_small
    TextSize.MEDIUM -> R.string.size_medium
    TextSize.LARGE -> R.string.size_large
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = icon,
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange, enabled = enabled) },
        modifier = Modifier.clickable(enabled = enabled) { onChange(!checked) },
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}
