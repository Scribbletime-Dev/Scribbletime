package io.github.scribbletime.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalConfiguration
import io.github.scribbletime.ui.theme.paper
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.scribbletime.ui.theme.LocalVintage
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.toMinutes
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Markdown
import io.github.scribbletime.ui.Mood
import io.github.scribbletime.ui.MoodDot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(vm: DiaryViewModel, date: LocalDate, noteId: Long, onBack: () -> Unit) {
    var preview by rememberSaveable { mutableStateOf(false) }
    val editor = rememberNoteEditorState(vm, date, noteId)
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            VintageTopBar(
                title = {
                    Text(
                        if (date == LocalDate.now()) stringResource(R.string.today)
                        else date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { editor.starred = !editor.starred }, enabled = editor.loaded) {
                        Icon(
                            if (editor.starred) Icons.Filled.Star else Icons.Filled.StarBorder,
                            stringResource(if (editor.starred) R.string.unstar_note else R.string.star_note),
                            tint = if (editor.starred) LocalVintage.current.gold else LocalContentColor.current,
                        )
                    }
                    IconButton(onClick = { preview = !preview }) {
                        Icon(
                            if (preview) Icons.Filled.Edit else Icons.Filled.Visibility,
                            stringResource(if (preview) R.string.edit else R.string.preview),
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }, enabled = editor.loaded) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.delete_note))
                    }
                },
            )
        },
    ) { padding ->
        NoteEditor(vm, editor, preview, Modifier.padding(padding).imePadding())
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_note)) },
            text = { Text(stringResource(R.string.delete_note_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    editor.delete()
                    onBack()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

data class Snapshot(
    val time: Int,
    val text: String,
    val mood: Int,
    val tags: List<String>,
    val photos: List<String>,
    val starred: Boolean,
)

/** Holds one note while it is edited, and autosaves it. */
class NoteEditorState(
    private val vm: DiaryViewModel,
    private val date: LocalDate,
    initialId: Long,
) {
    var id by mutableLongStateOf(initialId)
    var createdAt by mutableLongStateOf(System.currentTimeMillis())
    var time by mutableIntStateOf(
        if (date == LocalDate.now()) LocalTime.now().toMinutes() else 12 * 60,
    )
    var value by mutableStateOf(TextFieldValue(""))
    var mood by mutableIntStateOf(0)
    var tags by mutableStateOf(listOf<String>())
    var photos by mutableStateOf(listOf<String>())
    var starred by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    private var saved by mutableStateOf(Snapshot(time, "", 0, emptyList(), emptyList(), false))
    private var deleted = false

    val snapshot: Snapshot get() = Snapshot(time, value.text, mood, tags, photos, starred)
    val isDirty: Boolean get() = loaded && !deleted && snapshot != saved

    suspend fun load() {
        val note = if (id != 0L) vm.note(id) else null
        if (note != null) {
            createdAt = note.createdAt
            time = note.time
            value = TextFieldValue(note.text)
            mood = note.mood
            tags = note.tags
            photos = note.photos
            starred = note.starred
        }
        saved = snapshot
        loaded = true
    }

    private fun toEntry(s: Snapshot) = Entry(
        id = id,
        date = date.toString(),
        time = s.time,
        text = s.text,
        mood = s.mood,
        tags = s.tags,
        photos = s.photos,
        starred = s.starred,
        createdAt = createdAt,
    )

    fun saveNow() {
        if (!isDirty) return
        val s = snapshot
        saved = s
        vm.save(toEntry(s)) { newId -> if (newId != 0L) id = newId }
    }

    fun delete() {
        deleted = true
        vm.deleteNote(toEntry(snapshot))
    }
}

@Composable
private fun rememberNoteEditorState(vm: DiaryViewModel, date: LocalDate, noteId: Long): NoteEditorState {
    val state = remember(date, noteId) { NoteEditorState(vm, date, noteId) }
    LaunchedEffect(state) { state.load() }
    // Autosave shortly after typing stops.
    LaunchedEffect(state, state.snapshot, state.loaded) {
        if (!state.isDirty) return@LaunchedEffect
        delay(600)
        state.saveNow()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { state.saveNow() }
    DisposableEffect(state) { onDispose { state.saveNow() } }
    return state
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteEditor(vm: DiaryViewModel, editor: NoteEditorState, preview: Boolean, modifier: Modifier) {
    var value by editor::value
    var mood by editor::mood
    var tags by editor::tags
    var photos by editor::photos
    val loaded = editor.loaded
    val context = LocalContext.current
    var showNewTag by remember { mutableStateOf(false) }
    var showMoods by remember { mutableStateOf(false) }
    var showTags by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val allTags by vm.allTags.collectAsStateWithLifecycle()

    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        scope.launch {
            val added = uris.mapNotNull { runCatching { vm.importPhoto(it) }.getOrNull() }
            photos = photos + added
        }
    }

    val prompts = stringArrayResource(R.array.prompts)
    val templateNames = stringArrayResource(R.array.template_names)
    val templateBodies = stringArrayResource(R.array.template_bodies)

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Time, mood, tags and photo in one compact row; the choices open in sheets.
        // The time lives here, not in the top bar, so the bar keeps room for the title.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            AssistChip(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> editor.time = h * 60 + m },
                        editor.time / 60,
                        editor.time % 60,
                        DateFormat.is24HourFormat(context),
                    ).show()
                },
                label = {
                    Text(
                        LocalTime.of(editor.time / 60, editor.time % 60)
                            .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Schedule, stringResource(R.string.time), Modifier.size(18.dp)) },
                enabled = loaded,
            )
            val chosen = Mood.of(mood)
            AssistChip(
                onClick = { showMoods = true },
                label = { Text(if (chosen != null) stringResource(chosen.label) else stringResource(R.string.select_mood)) },
                leadingIcon = { if (chosen != null) MoodDot(chosen.color) },
                enabled = loaded,
            )
            tags.forEach { tag ->
                InputChip(
                    selected = true,
                    onClick = { tags = tags - tag },
                    label = { Text(tag) },
                    trailingIcon = {
                        Icon(Icons.Filled.Close, stringResource(R.string.remove_tag, tag), Modifier.size(16.dp))
                    },
                    enabled = loaded,
                )
            }
            AssistChip(
                onClick = { showTags = true },
                label = { Text(stringResource(R.string.add_tag)) },
                enabled = loaded,
            )
            IconButton(
                onClick = { pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = loaded,
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, stringResource(R.string.add_photo))
            }
        }

        // Formatting toolbar
        if (!preview) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolButton(Icons.Filled.FormatBold, R.string.format_bold) { value = value.wrap("**") }
                ToolButton(Icons.Filled.FormatItalic, R.string.format_italic) { value = value.wrap("*") }
                ToolButton(Icons.Filled.Title, R.string.format_heading) { value = value.toggleLinePrefix("# ") }
                ToolButton(Icons.AutoMirrored.Filled.FormatListBulleted, R.string.format_bullet) { value = value.toggleLinePrefix("- ") }
                ToolButton(Icons.Filled.CheckBox, R.string.format_task) { value = value.toggleLinePrefix("- [ ] ") }
                ToolButton(Icons.Filled.Lightbulb, R.string.prompt) {
                    if (prompts.isNotEmpty()) value = value.insertBlock(prompts.random() + "\n")
                }
                Box {
                    var menu by remember { mutableStateOf(false) }
                    ToolButton(Icons.Filled.Description, R.string.template) { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        templateNames.forEachIndexed { i, name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    menu = false
                                    value = value.insertBlock(templateBodies.getOrElse(i) { "" })
                                },
                            )
                        }
                    }
                }
            }
        }

        // Text
        if (preview) {
            Text(
                if (value.text.isBlank()) androidx.compose.ui.text.AnnotatedString(stringResource(R.string.editor_placeholder))
                else Markdown.render(value.text),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            )
        } else {
            RuledTextField(
                value = value,
                onValueChange = { value = it },
                enabled = loaded,
                placeholder = stringResource(R.string.editor_placeholder),
            )
        }
        // Photos, below the text
        if (photos.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.forEach { name ->
                    Box {
                        PhotoImage(
                            vm.photoFile(name),
                            maxPx = 320,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewing = name },
                        )
                        IconButton(
                            onClick = {
                                photos = photos - name
                                vm.deletePhoto(name)
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                        ) {
                            Icon(Icons.Filled.Close, stringResource(R.string.remove_photo), tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        Text(
            if (editor.isDirty) stringResource(R.string.saving) else if (loaded) stringResource(R.string.saved) else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

    }

    if (showMoods) {
        PaperSheet(onDismiss = { showMoods = false }) {
            SheetTitle(stringResource(R.string.select_mood))
            Mood.values().forEach { m ->
                SheetRow(selected = mood == m.value, onClick = { mood = m.value; showMoods = false }) {
                    MoodDot(m.color)
                    Text(stringResource(m.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                }
            }
            if (mood != 0) {
                SheetRow(selected = false, onClick = { mood = 0; showMoods = false }) {
                    Text(
                        stringResource(R.string.no_mood),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 24.dp),
                    )
                }
            }
        }
    }

    if (showTags) {
        PaperSheet(onDismiss = { showTags = false }) {
            SheetTitle(stringResource(R.string.tags))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (allTags + tags).distinct().forEach { tag ->
                    FilterChip(
                        selected = tag in tags,
                        onClick = { tags = if (tag in tags) tags - tag else tags + tag },
                        label = { Text(tag) },
                    )
                }
                AssistChip(onClick = { showNewTag = true }, label = { Text(stringResource(R.string.new_tag)) })
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showTags = false }) { Text(stringResource(R.string.done)) }
            }
        }
    }

    if (showNewTag) {
        TextInputDialog(
            title = stringResource(R.string.new_tag),
            initial = "",
            onDismiss = { showNewTag = false },
            onConfirm = { name ->
                showNewTag = false
                val tag = name.trim()
                if (tag.isNotEmpty()) {
                    vm.addTag(tag)
                    if (tag !in tags) tags = tags + tag
                }
            },
        )
    }

    viewing?.let { name ->
        Dialog(
            onDismissRequest = { viewing = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { viewing = null },
                contentAlignment = Alignment.Center,
            ) {
                PhotoImage(vm.photoFile(name), maxPx = 2048, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
    }
}

/** A bottom sheet on paper, like the filter sheet in Entries. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaperSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val v = LocalVintage.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .paper()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(v.line, RoundedCornerShape(2.dp))
                    .align(Alignment.CenterHorizontally),
            )
            content()
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}

@Composable
private fun SheetRow(selected: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) LocalVintage.current.wax.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(icon, stringResource(label)) }
}

// ---- Text editing helpers ------------------------------------------------------------------

/** Wraps the selection in [marker] (e.g. ** for bold), or inserts an empty pair at the cursor. */
private fun TextFieldValue.wrap(marker: String): TextFieldValue {
    val start = selection.min
    val end = selection.max
    val selected = text.substring(start, end)
    val next = text.substring(0, start) + marker + selected + marker + text.substring(end)
    val cursor = if (selected.isEmpty()) start + marker.length else end + marker.length * 2
    return copy(text = next, selection = TextRange(cursor))
}

/** Adds or removes [prefix] at the start of the current line. */
private fun TextFieldValue.toggleLinePrefix(prefix: String): TextFieldValue {
    val lineStart = if (selection.min == 0) 0 else text.lastIndexOf('\n', selection.min - 1) + 1
    return if (text.startsWith(prefix, lineStart)) {
        copy(
            text = text.removeRange(lineStart, lineStart + prefix.length),
            selection = TextRange((selection.min - prefix.length).coerceAtLeast(lineStart)),
        )
    } else {
        copy(
            text = text.substring(0, lineStart) + prefix + text.substring(lineStart),
            selection = TextRange(selection.min + prefix.length),
        )
    }
}

/** Inserts [block] at the cursor, on its own line. */
private fun TextFieldValue.insertBlock(block: String): TextFieldValue {
    val at = selection.max
    val needsBreak = at > 0 && text[at - 1] != '\n'
    val insert = (if (needsBreak) "\n" else "") + block
    return copy(text = text.substring(0, at) + insert + text.substring(at), selection = TextRange(at + insert.length))
}

/**
 * The writing area: text on blue-grey ruled lines with a soft red margin, like a notebook page.
 * Line spacing follows the chosen font and text size, so text always sits on the lines.
 */
@Composable
private fun RuledTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    enabled: Boolean,
    placeholder: String,
) {
    val v = LocalVintage.current
    val base = MaterialTheme.typography.bodyLarge
    val lineHeight = base.fontSize * 1.65f
    // Every line exactly one rule high (no trimming above the first line), so text stays on the rules.
    val style = base.copy(
        color = v.ink,
        lineHeight = lineHeight,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    val linePx = with(density) { lineHeight.toPx() }
    val top = 4.dp
    val marginX = 12.dp
    val textStart = 24.dp

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        textStyle = style,
        cursorBrush = SolidColor(v.ink),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        onTextLayout = { layout = it },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = (LocalConfiguration.current.screenHeightDp * 0.6f).dp)
            .drawBehind {
                val w = 1.dp.toPx()
                val topPx = top.toPx()
                // Measure the real text layout (it follows the phone's font size), so the rules
                // have exactly the spacing of the text: a rule just under each baseline.
                val l = layout?.takeIf { it.lineCount > 0 }
                val step = l?.let { it.getLineBottom(0) - it.getLineTop(0) }?.takeIf { it > 0f } ?: linePx
                val baseline = l?.getLineBaseline(0) ?: (step * 0.7f)
                val gap = (step - baseline).coerceAtLeast(0f) * 0.35f
                var y = topPx + baseline + gap
                while (y < size.height) {
                    drawLine(v.rule, Offset(0f, y), Offset(size.width, y), w)
                    y += step
                }
                val x = marginX.toPx()
                drawLine(v.margin, Offset(x, 0f), Offset(x, size.height), w)
            }
            .padding(start = textStart, end = 16.dp, top = top, bottom = 24.dp),
        decorationBox = { inner ->
            Box {
                if (value.text.isEmpty()) {
                    Text(placeholder, style = style.copy(color = v.muted, fontStyle = FontStyle.Italic))
                }
                inner()
            }
        },
    )
}
