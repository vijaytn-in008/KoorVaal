package com.focusforge.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focusforge.app.data.repository.DailyNoteEntry
import com.focusforge.app.data.repository.DailyNotesStorage
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.Indigo500
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun copyNoteToClipboard(context: Context, note: DailyNoteEntry) {
    copyPlainTextToClipboard(context, DailyNotesStorage.formatForCopy(note), "Note copied")
}

fun copyPlainTextToClipboard(context: Context, text: String, toastMessage: String = "Copied to clipboard") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("KoorVaal Note", text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

fun shareNoteText(context: Context, note: DailyNoteEntry) {
    val formatted = DailyNotesStorage.formatForCopy(note)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "KoorVaal Note (${note.dateKey})" })
        putExtra(Intent.EXTRA_TEXT, formatted)
    }
    context.startActivity(Intent.createChooser(intent, "Share Note"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotePreviewCard(
    note: DailyNoteEntry,
    isDark: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    showDateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSanctuarySpacing.current
    val timeStr = remember(note.updatedAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }
    val topicAccent = when (note.topic.lowercase()) {
        "win" -> Emerald500
        "idea" -> Amber500
        "study", "project" -> Indigo500
        else -> Emerald500
    }
    val readableAccent = adaptiveAccentTextColor(topicAccent, isDark)

    ForgeCard(
        level = GlassLevel.SUBTLE,
        accentColor = if (note.isPinned) Amber500 else topicAccent,
        borderColor = if (note.isPinned) Amber500.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        onClick = onOpen,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.listRowPaddingH, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = adaptiveAccentTextColor(Amber500, isDark),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (note.topic.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = topicAccent.copy(alpha = if (isDark) 0.18f else 0.12f)
                        ) {
                            Text(
                                text = note.topic,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = readableAccent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (showDateBadge && note.dateKey.isNotBlank()) "${note.dateKey} • $timeStr" else timeStr,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy note",
                            tint = readableAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                            tint = if (note.isPinned) adaptiveAccentTextColor(Amber500, isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (note.title.isNotBlank()) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.text.isNotBlank()) {
                Text(
                    text = note.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (note.title.isNotBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = if (note.isLongNote) 3 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.tags.isNotEmpty() || note.isLongNote) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (note.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            note.tags.take(4).forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = readableAccent
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (note.isLongNote) {
                        Text(
                            text = "Open • ${note.wordCount} words",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = readableAccent
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteReaderEditorDialog(
    initialNote: DailyNoteEntry?,
    defaultDateKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
    initialDraftText: String = "",
    onSave: (title: String, text: String, topic: String, tags: List<String>, isPinned: Boolean, dateKey: String) -> Unit,
    onToggleChecklist: ((String, Int) -> DailyNoteEntry?)? = null,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val readableEmerald = adaptiveAccentTextColor(Emerald500, isDark)
    val availableTopics = remember(initialNote) { DailyNotesStorage.availableTopics(context) }

    var isEditMode by remember(initialNote) {
        mutableStateOf(initialNote == null)
    }
    var title by remember(initialNote) { mutableStateOf(initialNote?.title.orEmpty()) }
    var body by remember(initialNote, initialDraftText) {
        mutableStateOf(initialNote?.text ?: initialDraftText)
    }
    var topic by remember(initialNote) {
        mutableStateOf(initialNote?.topic?.ifBlank { "General" } ?: "General")
    }
    var customTopics by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCustomTopicDialog by remember { mutableStateOf(false) }
    var customTopicInput by remember { mutableStateOf("") }

    var tags by remember(initialNote) { mutableStateOf(initialNote?.tags.orEmpty()) }
    var tagInput by remember { mutableStateOf("") }
    var isPinned by remember(initialNote) { mutableStateOf(initialNote?.isPinned ?: false) }
    var dateKey by remember(initialNote, defaultDateKey) {
        mutableStateOf(initialNote?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wordCount = remember(title, body) {
        listOf(title, body).joinToString(" ").trim().split(Regex("""\s+""")).count { it.isNotBlank() }
    }

    val currentPreviewEntry = remember(initialNote, title, body, topic, tags, isPinned, dateKey) {
        DailyNoteEntry(
            id = initialNote?.id ?: "draft",
            dateKey = dateKey,
            title = title.trim(),
            text = body.trim(),
            topic = topic.trim(),
            tags = tags,
            isPinned = isPinned,
            createdAt = initialNote?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        dateKey = ActivityProgressCalculator.dateKey(millis)
                    }
                    showDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    if (showCustomTopicDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTopicDialog = false },
            title = { Text("Custom Topic") },
            text = {
                OutlinedTextField(
                    value = customTopicInput,
                    onValueChange = { customTopicInput = it },
                    label = { Text("Topic name") },
                    placeholder = { Text("e.g., Physics, Startup, Finance, Book Notes") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = customTopicInput.trim().isNotEmpty(),
                    onClick = {
                        val clean = customTopicInput.trim()
                        if (clean.isNotEmpty()) {
                            customTopics = (customTopics + clean).distinct()
                            topic = clean
                        }
                        customTopicInput = ""
                        showCustomTopicDialog = false
                    }
                ) { Text("Use Topic") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTopicDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm && initialNote != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this note?") },
            text = { Text("This note will be removed from your local vault.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialNote.id)
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close note")
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (initialNote == null) "New Note" else if (isEditMode) "Edit Note" else "Note Reader",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$dateKey • $wordCount words",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = readableEmerald
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { copyNoteToClipboard(context, currentPreviewEntry) }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy note")
                            }
                            IconButton(
                                onClick = { isPinned = !isPinned }
                            ) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = if (isPinned) "Unpin" else "Pin",
                                    tint = if (isPinned) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (initialNote != null) {
                                IconButton(onClick = { isEditMode = !isEditMode }) {
                                    Icon(
                                        imageVector = if (isEditMode) Icons.Default.MenuBook else Icons.Default.Edit,
                                        contentDescription = if (isEditMode) "Read mode" else "Edit mode"
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isEditMode && initialNote != null) {
                    // Obsidian-inspired Clean Reader Mode with interactive checklists
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (topic.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Emerald500.copy(alpha = if (isDark) 0.18f else 0.12f)
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = readableEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            tags.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "#$t",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                body.lines().forEachIndexed { idx, rawLine ->
                                    val trimmed = rawLine.trimStart()
                                    when {
                                        trimmed == "---" || trimmed == "───" -> {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 6.dp),
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                            )
                                        }
                                        trimmed.startsWith("## ") -> {
                                            Text(
                                                text = trimmed.removePrefix("## "),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = readableEmerald,
                                                modifier = Modifier.padding(top = 6.dp)
                                            )
                                        }
                                        trimmed.startsWith("# ") -> {
                                            Text(
                                                text = trimmed.removePrefix("# "),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(top = 8.dp)
                                            )
                                        }
                                        trimmed.startsWith("☐ ") || trimmed.startsWith("☑ ") -> {
                                            val checked = trimmed.startsWith("☑ ")
                                            val label = trimmed.drop(2)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        val updated = onToggleChecklist?.invoke(initialNote.id, idx)
                                                        if (updated != null) {
                                                            body = updated.text
                                                        }
                                                    }
                                                    .padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                                    contentDescription = null,
                                                    tint = if (checked) readableEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    textDecoration = if (checked) TextDecoration.LineThrough else null,
                                                    color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        trimmed.startsWith("- ") || trimmed.startsWith("• ") -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("•", color = readableEmerald, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = trimmed.drop(2),
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                        trimmed.isEmpty() -> {
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        else -> {
                                            Text(
                                                text = rawLine,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reader Bottom Bar
                    Surface(tonalElevation = 3.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { copyNoteToClipboard(context, currentPreviewEntry) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            OutlinedButton(
                                onClick = { shareNoteText(context, currentPreviewEntry) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                            Button(
                                onClick = { isEditMode = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit")
                            }
                        }
                    }
                } else {
                    // Rich Obsidian-inspired Mobile Editor Mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Date + Topics Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Topic & Date",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            ForgeActionPill(
                                text = "📅 $dateKey",
                                onClick = { showDatePicker = true }
                            )
                        }

                        val allTopics = remember(availableTopics, customTopics) {
                            (availableTopics + customTopics).distinct()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allTopics.forEach { t ->
                                ForgeActionPill(
                                    text = t,
                                    isPrimary = topic.equals(t, ignoreCase = true),
                                    onClick = { topic = t }
                                )
                            }
                            ForgeActionPill(
                                text = "+ Custom",
                                onClick = { showCustomTopicDialog = true }
                            )
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title (optional)") },
                            placeholder = { Text("Note heading or subject...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Quick Formatting Toolbar (Obsidian / Mobile Notes feel)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "• Bullet" to {
                                    body = if (body.isBlank() || body.endsWith("\n")) "${body}• " else "$body\n• "
                                },
                                "☐ Check" to {
                                    body = if (body.isBlank() || body.endsWith("\n")) "${body}☐ " else "$body\n☐ "
                                },
                                "## Heading" to {
                                    body = if (body.isBlank() || body.endsWith("\n")) "${body}## " else "$body\n## "
                                },
                                "─── Line" to {
                                    body = if (body.isBlank()) "───\n" else "$body\n───\n"
                                },
                                "🕒 Time" to {
                                    val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                                    body = if (body.isBlank() || body.endsWith("\n") || body.endsWith(" ")) "$body$stamp " else "$body $stamp "
                                }
                            ).forEach { (label, action) ->
                                Surface(
                                    onClick = action,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Write anything (short thought or full page)") },
                            placeholder = { Text("Ideas, study summary, reflections, checklists, AI context...") },
                            singleLine = false,
                            minLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Obsidian-style #tags
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = tagInput,
                                onValueChange = { tagInput = it },
                                label = { Text("Add #tag (for search & AI)") },
                                placeholder = { Text("e.g., exams, ai, health") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = tagInput.trim().removePrefix("#").isNotEmpty(),
                                onClick = {
                                    val clean = tagInput.trim().removePrefix("#").replace(Regex("""\s+"""), "-")
                                    if (clean.isNotEmpty() && clean !in tags) {
                                        tags = tags + clean
                                    }
                                    tagInput = ""
                                }
                            ) {
                                Text("+ Tag")
                            }
                        }
                        if (tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tags.forEach { t ->
                                    Surface(
                                        onClick = { tags = tags - t },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Emerald500.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "#$t ✕",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = readableEmerald,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sticky Editor Bottom Bar
                    Surface(tonalElevation = 3.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (initialNote != null && onDelete != null) {
                                IconButton(onClick = { showDeleteConfirm = true }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { copyNoteToClipboard(context, currentPreviewEntry) },
                                enabled = title.isNotBlank() || body.isNotBlank(),
                                modifier = Modifier.weight(0.42f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy")
                            }
                            Button(
                                enabled = title.trim().isNotEmpty() || body.trim().isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                onClick = {
                                    onSave(title, body, topic, tags, isPinned, dateKey)
                                },
                                modifier = Modifier.weight(0.58f)
                            ) {
                                Text("Save Note", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllNotesVaultDialog(
    onOpenNote: (DailyNoteEntry) -> Unit,
    onNewNote: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val revision by DailyNotesStorage.revision.collectAsState()
    val allNotes = remember(revision) { DailyNotesStorage.loadAll(context) }
    var query by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("All") }

    val topicFilters = remember(allNotes) {
        val dynamicTopics = allNotes.mapNotNull { it.topic.trim().takeIf { t -> t.isNotEmpty() } }.distinct()
        listOf("All", "Pinned") + dynamicTopics
    }

    val filtered = remember(allNotes, query, selectedTopic) {
        val q = query.trim().lowercase()
        allNotes.filter { note ->
            val topicOk = when (selectedTopic) {
                "All" -> true
                "Pinned" -> note.isPinned
                else -> note.topic.equals(selectedTopic, ignoreCase = true)
            }
            val queryOk = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.text.lowercase().contains(q) ||
                note.topic.lowercase().contains(q) ||
                note.tags.any { it.lowercase().contains(q) } ||
                note.dateKey.contains(q)
            topicOk && queryOk
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Notes Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${allNotes.size} notes • AI & Backup Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = adaptiveAccentTextColor(Emerald500, isDark)
                            )
                        }
                        ForgeActionPill(
                            text = "+ New",
                            isPrimary = true,
                            onClick = onNewNote
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search notes, topics, #tags, dates...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topicFilters.forEach { filter ->
                            ForgeActionPill(
                                text = filter,
                                isPrimary = selectedTopic == filter,
                                onClick = { selectedTopic = filter }
                            )
                        }
                    }

                    if (filtered.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filtered.size} matching note${if (filtered.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    val bundle = DailyNotesStorage.formatBundleForCopy(
                                        filtered,
                                        "KoorVaal Notes ($selectedTopic)"
                                    )
                                    copyPlainTextToClipboard(
                                        context,
                                        bundle,
                                        "Copied ${filtered.size} notes"
                                    )
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy All (${filtered.size})")
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No matching notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Capture ideas, study notes, or daily reflections on any topic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onNewNote) { Text("Write a Note") }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { note ->
                            NotePreviewCard(
                                note = note,
                                isDark = isDark,
                                showDateBadge = true,
                                onOpen = { onOpenNote(note) },
                                onCopy = { copyNoteToClipboard(context, note) },
                                onTogglePin = { DailyNotesStorage.togglePin(context, note.id) },
                                onDelete = { DailyNotesStorage.deleteNote(context, note.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
