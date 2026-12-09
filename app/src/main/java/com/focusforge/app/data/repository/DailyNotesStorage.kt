package com.focusforge.app.data.repository

import android.content.Context
import com.focusforge.app.scheduling.ActivityProgressCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DailyNoteEntry(
    val id: String,
    val dateKey: String,
    val title: String = "",
    val text: String,
    val topic: String = "",
    val tags: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long = createdAt
) {
    val wordCount: Int
        get() = listOf(title, text)
            .joinToString(" ")
            .trim()
            .split(Regex("""\s+"""))
            .count { it.isNotBlank() }

    val isLongNote: Boolean
        get() = title.isNotBlank() || text.length > 140 || text.lines().size > 3
}

object DailyNotesStorage {
    private const val PREFS = "koorvaal_daily_notes"
    private const val KEY_JSON = "notes_json"

    val DEFAULT_TOPICS = listOf("General", "Win", "Idea", "Study", "Reflection", "Project", "Journal", "Health")

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun loadAll(context: Context): List<DailyNoteEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val rawText = o.optString("text", "")
                    val rawTopic = o.optString("topic", "").trim()
                    val (cleanTopic, cleanText) = extractLegacyBracketTopic(rawText, rawTopic)
                    val tagsArr = o.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (t in 0 until tagsArr.length()) {
                                val tag = tagsArr.optString(t, "").trim().removePrefix("#")
                                if (tag.isNotEmpty()) add(tag)
                            }
                        }
                    }.distinct()
                    val createdAt = o.optLong("createdAt", 0L)
                    val updatedAt = o.optLong("updatedAt", createdAt).let { if (it > 0L) it else createdAt }
                    add(
                        DailyNoteEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            dateKey = o.optString("dateKey", ""),
                            title = o.optString("title", "").trim(),
                            text = cleanText,
                            topic = cleanTopic,
                            tags = tags,
                            isPinned = o.optBoolean("isPinned", false),
                            createdAt = createdAt,
                            updatedAt = updatedAt
                        )
                    )
                }
            }.sortedWith(
                compareByDescending<DailyNoteEntry> { it.isPinned }
                    .thenByDescending { it.updatedAt }
                    .thenByDescending { it.createdAt }
            )
        }.getOrDefault(emptyList())
    }

    fun loadForDate(context: Context, dateKey: String): List<DailyNoteEntry> {
        return loadAll(context).filter { it.dateKey == dateKey }
    }

    fun loadForToday(context: Context): List<DailyNoteEntry> {
        val today = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        return loadForDate(context, today)
    }

    fun availableTopics(context: Context): List<String> {
        val custom = loadAll(context).mapNotNull { it.topic.trim().takeIf { t -> t.isNotEmpty() } }
        return (DEFAULT_TOPICS + custom).distinct()
    }

    fun addNote(
        context: Context,
        text: String,
        dateKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
        title: String = "",
        topic: String = "",
        tags: List<String> = emptyList(),
        isPinned: Boolean = false
    ): List<DailyNoteEntry> {
        val (cleanTopic, cleanBody) = extractLegacyBracketTopic(text.trim(), topic.trim())
        val cleanTitle = title.trim()
        if (cleanBody.isEmpty() && cleanTitle.isEmpty()) return loadForDate(context, dateKey)
        val now = System.currentTimeMillis()
        val current = loadAll(context).toMutableList()
        current.add(
            0,
            DailyNoteEntry(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                title = cleanTitle,
                text = cleanBody,
                topic = cleanTopic,
                tags = normalizeTags(tags),
                isPinned = isPinned,
                createdAt = now,
                updatedAt = now
            )
        )
        saveAll(context, current)
        return loadForDate(context, dateKey)
    }

    fun updateNote(
        context: Context,
        noteId: String,
        title: String,
        text: String,
        topic: String,
        tags: List<String>,
        isPinned: Boolean,
        dateKey: String? = null
    ): List<DailyNoteEntry> {
        val cleanTitle = title.trim()
        val (cleanTopic, cleanBody) = extractLegacyBracketTopic(text.trim(), topic.trim())
        if (cleanBody.isEmpty() && cleanTitle.isEmpty()) return loadForToday(context)
        val now = System.currentTimeMillis()
        val current = loadAll(context).map { existing ->
            if (existing.id == noteId) {
                existing.copy(
                    dateKey = dateKey ?: existing.dateKey,
                    title = cleanTitle,
                    text = cleanBody,
                    topic = cleanTopic,
                    tags = normalizeTags(tags),
                    isPinned = isPinned,
                    updatedAt = now
                )
            } else {
                existing
            }
        }
        saveAll(context, current)
        return loadForToday(context)
    }

    fun togglePin(context: Context, noteId: String) {
        val now = System.currentTimeMillis()
        val updated = loadAll(context).map { note ->
            if (note.id == noteId) note.copy(isPinned = !note.isPinned, updatedAt = now) else note
        }
        saveAll(context, updated)
    }

    fun toggleChecklistLine(context: Context, noteId: String, lineIndex: Int): DailyNoteEntry? {
        val now = System.currentTimeMillis()
        var changed: DailyNoteEntry? = null
        val updated = loadAll(context).map { note ->
            if (note.id != noteId) return@map note
            val lines = note.text.lines().toMutableList()
            if (lineIndex in lines.indices) {
                val line = lines[lineIndex]
                val trimmedStart = line.trimStart()
                val indent = line.substring(0, line.length - trimmedStart.length)
                lines[lineIndex] = when {
                    trimmedStart.startsWith("☐ ") -> indent + "☑ " + trimmedStart.removePrefix("☐ ")
                    trimmedStart.startsWith("☑ ") -> indent + "☐ " + trimmedStart.removePrefix("☑ ")
                    else -> line
                }
                val next = note.copy(text = lines.joinToString("\n"), updatedAt = now)
                changed = next
                next
            } else {
                note
            }
        }
        saveAll(context, updated)
        return changed
    }

    fun deleteNote(context: Context, noteId: String): List<DailyNoteEntry> {
        val today = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        val updated = loadAll(context).filterNot { it.id == noteId }
        saveAll(context, updated)
        return updated.filter { it.dateKey == today }
    }

    fun formatForCopy(note: DailyNoteEntry): String {
        return buildString {
            if (note.title.isNotBlank()) {
                appendLine(note.title)
            }
            val meta = buildList {
                if (note.topic.isNotBlank()) add("Topic: ${note.topic}")
                if (note.dateKey.isNotBlank()) add("Date: ${note.dateKey}")
                if (note.tags.isNotEmpty()) add(note.tags.joinToString(" ") { "#$it" })
            }
            if (meta.isNotEmpty()) {
                appendLine(meta.joinToString(" • "))
            }
            if (note.title.isNotBlank() || meta.isNotEmpty()) {
                appendLine()
            }
            append(note.text.trim())
        }.trim()
    }

    fun formatBundleForCopy(notes: List<DailyNoteEntry>, heading: String = "KoorVaal Notes"): String {
        if (notes.isEmpty()) return ""
        return buildString {
            appendLine(heading)
            appendLine("────────────────────")
            notes.forEachIndexed { idx, note ->
                append(formatForCopy(note))
                if (idx < notes.lastIndex) {
                    appendLine()
                    appendLine()
                    appendLine("────────────────────")
                }
            }
        }.trim()
    }

    fun exportJsonArray(context: Context): JSONArray {
        return JSONArray().apply {
            loadAll(context).forEach { n ->
                put(toJsonObject(n))
            }
        }
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val existing = loadAll(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }
            val rawText = o.optString("text", "").trim()
            val rawTitle = o.optString("title", "").trim()
            val rawTopic = o.optString("topic", "").trim()
            val (cleanTopic, cleanText) = extractLegacyBracketTopic(rawText, rawTopic)
            val tagsArr = o.optJSONArray("tags")
            val tags = buildList {
                if (tagsArr != null) {
                    for (t in 0 until tagsArr.length()) {
                        val tag = tagsArr.optString(t, "").trim().removePrefix("#")
                        if (tag.isNotEmpty()) add(tag)
                    }
                }
            }
            if (cleanText.isNotEmpty() || rawTitle.isNotEmpty()) {
                val created = o.optLong("createdAt", System.currentTimeMillis())
                existing[id] = DailyNoteEntry(
                    id = id,
                    dateKey = o.optString("dateKey", ""),
                    title = rawTitle,
                    text = cleanText,
                    topic = cleanTopic,
                    tags = normalizeTags(tags),
                    isPinned = o.optBoolean("isPinned", false),
                    createdAt = created,
                    updatedAt = o.optLong("updatedAt", created)
                )
            }
        }
        saveAll(context, existing.values.sortedWith(
            compareByDescending<DailyNoteEntry> { it.isPinned }.thenByDescending { it.updatedAt }
        ))
    }

    private fun extractLegacyBracketTopic(rawText: String, rawTopic: String): Pair<String, String> {
        if (rawTopic.isNotBlank()) {
            return rawTopic to rawText
        }
        val match = Regex("""^\[([^\]]+)\]\s*(.*)$""", RegexOption.DOT_MATCHES_ALL).find(rawText.trim())
        return if (match != null) {
            match.groupValues[1].trim() to match.groupValues[2].trim()
        } else {
            "" to rawText
        }
    }

    private fun normalizeTags(tags: List<String>): List<String> {
        return tags.map { it.trim().removePrefix("#").replace(Regex("""\s+"""), "-") }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun toJsonObject(n: DailyNoteEntry): JSONObject {
        return JSONObject().apply {
            put("id", n.id)
            put("dateKey", n.dateKey)
            put("title", n.title)
            put("text", n.text)
            put("topic", n.topic)
            put("tags", JSONArray(n.tags))
            put("isPinned", n.isPinned)
            put("createdAt", n.createdAt)
            put("updatedAt", n.updatedAt)
        }
    }

    private fun saveAll(context: Context, list: List<DailyNoteEntry>) {
        val arr = JSONArray().apply {
            list.forEach { n -> put(toJsonObject(n)) }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, arr.toString())
            .apply()
        _revision.value += 1
    }
}
