package com.focusforge.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local storage for unfinished Task, Time-Block, and Activity drafts.
 * Lets users save work-in-progress forms as drafts without cluttering active schedules.
 */
data class SavedItemDraft(
    val id: String,
    val kind: String, // TASK | EVENT | ACTIVITY
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val updatedAt: Long
)

object ItemDraftStorage {
    private const val PREFS_NAME = "koorvaal_item_drafts"
    private const val KEY_DRAFTS_JSON = "saved_drafts_v1"

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun listDrafts(context: Context, kindFilter: String? = null): List<SavedItemDraft> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DRAFTS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val kind = obj.optString("kind")
                    if (kindFilter != null && kind != kindFilter) continue
                    add(
                        SavedItemDraft(
                            id = obj.optString("id"),
                            kind = kind,
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            payloadJson = obj.optString("payloadJson"),
                            updatedAt = obj.optLong("updatedAt")
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDraft(
        context: Context,
        kind: String,
        title: String,
        subtitle: String,
        payload: JSONObject,
        existingDraftId: String? = null
    ): SavedItemDraft {
        val id = existingDraftId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val newEntry = SavedItemDraft(
            id = id,
            kind = kind,
            title = title.trim().ifBlank { "Untitled Draft" },
            subtitle = subtitle.trim(),
            payloadJson = payload.toString(),
            updatedAt = now
        )
        val remaining = listDrafts(context).filterNot { it.id == id }
        val updated = (listOf(newEntry) + remaining).take(30)
        persist(context, updated)
        return newEntry
    }

    fun deleteDraft(context: Context, draftId: String) {
        val remaining = listDrafts(context).filterNot { it.id == draftId }
        persist(context, remaining)
    }

    private fun persist(context: Context, drafts: List<SavedItemDraft>) {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("kind", d.kind)
                    put("title", d.title)
                    put("subtitle", d.subtitle)
                    put("payloadJson", d.payloadJson)
                    put("updatedAt", d.updatedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DRAFTS_JSON, arr.toString())
            .apply()
        _revision.value += 1
    }
}
