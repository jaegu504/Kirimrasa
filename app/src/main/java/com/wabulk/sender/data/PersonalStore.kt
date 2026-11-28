package com.wabulk.sender.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Settings and drafts of the optional "personal message per contact" feature. Lives in composer_prefs,
 * which BackupManager.PREF_FILES already backs up.
 */
object PersonalStore {
    private const val PREFS = "composer_prefs"
    private const val KEY_ENABLED = "personal_mode"
    private const val KEY_TABS_ON = "relation_templates_on"
    private const val KEY_TABS = "relation_templates"
    private val tabsSerializer = MapSerializer(String.serializer(), ListSerializer(String.serializer()))

    private var appContext: Context? = null
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(context: Context) {
        appContext = context.applicationContext
        _enabled.value = prefs()?.getBoolean(KEY_ENABLED, false) ?: false
    }

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        prefs()?.edit()?.putBoolean(KEY_ENABLED, on)?.apply()
    }

    fun loadTabsOn(): Boolean = prefs()?.getBoolean(KEY_TABS_ON, false) ?: false

    /** Bubble texts per relationship code; Umum stays in LastMessageStore like today. */
    fun loadTabs(): Map<String, List<String>> {
        val raw = prefs()?.getString(KEY_TABS, null) ?: return emptyMap()
        return try {
            Json.decodeFromString(tabsSerializer, raw)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveTabs(on: Boolean, tabs: Map<String, List<String>>) {
        prefs()?.edit()
            ?.putBoolean(KEY_TABS_ON, on)
            ?.putString(KEY_TABS, Json.encodeToString(tabsSerializer, tabs))
            ?.apply()
    }
}
