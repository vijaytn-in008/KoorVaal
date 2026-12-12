package com.focusforge.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists per-app daily screen-time budgets (in minutes) using SharedPreferences.
 * Exposes a reactive [StateFlow] so both Shield UI and [com.focusforge.app.service.AppBlockerService]
 * observe changes immediately without polling disk on every check.
 */
object AppTimeLimitStorage {

    private const val PREFS_NAME = "koorvaal_app_time_limits"
    private const val KEY_PREFIX = "limit_min_"

    private val _limitsFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    @Volatile
    private var initialized = false

    private fun ensureLoaded(context: Context): SharedPreferences {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    _limitsFlow.value = readAllFromPrefs(prefs)
                    initialized = true
                }
            }
        }
        return prefs
    }

    private fun readAllFromPrefs(prefs: SharedPreferences): Map<String, Int> {
        val result = linkedMapOf<String, Int>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(KEY_PREFIX)) {
                val pkg = key.removePrefix(KEY_PREFIX)
                val minutes = (value as? Number)?.toInt() ?: 0
                if (pkg.isNotBlank() && minutes > 0) {
                    result[pkg] = minutes
                }
            }
        }
        return result
    }

    fun limitsFlow(context: Context): StateFlow<Map<String, Int>> {
        ensureLoaded(context)
        return _limitsFlow.asStateFlow()
    }

    fun getAllLimits(context: Context): Map<String, Int> {
        ensureLoaded(context)
        return _limitsFlow.value
    }

    fun getLimitMinutes(context: Context, packageName: String): Int? {
        ensureLoaded(context)
        return _limitsFlow.value[packageName]
    }

    fun hasAnyLimit(context: Context): Boolean {
        ensureLoaded(context)
        return _limitsFlow.value.isNotEmpty()
    }

    fun setLimit(context: Context, packageName: String, limitMinutes: Int?) {
        val prefs = ensureLoaded(context)
        val cleanMinutes = limitMinutes?.takeIf { it > 0 }?.coerceAtMost(24 * 60)
        prefs.edit().apply {
            if (cleanMinutes == null) {
                remove("$KEY_PREFIX$packageName")
            } else {
                putInt("$KEY_PREFIX$packageName", cleanMinutes)
            }
        }.apply()

        val updated = _limitsFlow.value.toMutableMap()
        if (cleanMinutes == null) {
            updated.remove(packageName)
        } else {
            updated[packageName] = cleanMinutes
        }
        _limitsFlow.value = updated
    }
}
