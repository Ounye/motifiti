package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.motifitiDataStore by preferencesDataStore(name = "motifiti_preferences")

class MotifitiStore(private val context: Context) {

    private object Keys {
        val SAVED_LISTINGS = stringPreferencesKey("saved_listings_json")
        val RECENT_PAGES = stringPreferencesKey("recent_pages_json")
        val CHECKLIST_ITEMS = stringPreferencesKey("checklist_items_json")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
    }

    val savedListingsFlow: Flow<List<SavedListing>> =
        context.motifitiDataStore.data.map { prefs ->
            decodeSavedListings(prefs[Keys.SAVED_LISTINGS])
        }

    val recentPagesFlow: Flow<List<VisitedPage>> =
        context.motifitiDataStore.data.map { prefs ->
            decodeVisitedPages(prefs[Keys.RECENT_PAGES])
        }

    val checklistItemsFlow: Flow<List<ChecklistItem>> =
        context.motifitiDataStore.data.map { prefs ->
            decodeChecklist(prefs[Keys.CHECKLIST_ITEMS])
                .ifEmpty { MotifitiConstants.defaultChecklist() }
        }

    val darkThemeOverrideFlow: Flow<Boolean?> =
        context.motifitiDataStore.data.map { prefs ->
            prefs[Keys.DARK_THEME_ENABLED]
        }

    suspend fun saveListings(items: List<SavedListing>) {
        val json = JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("url", item.url)
                        put("savedAtMillis", item.savedAtMillis)
                    }
                )
            }
        }
        context.motifitiDataStore.edit { prefs ->
            prefs[Keys.SAVED_LISTINGS] = json.toString()
        }
    }

    suspend fun saveRecentPages(items: List<VisitedPage>) {
        val json = JSONArray().apply {
            items.take(MotifitiConstants.MAX_HISTORY_ITEMS).forEach { item ->
                put(
                    JSONObject().apply {
                        put("url", item.url)
                        put("title", item.title)
                        put("visitedAtMillis", item.visitedAtMillis)
                    }
                )
            }
        }
        context.motifitiDataStore.edit { prefs ->
            prefs[Keys.RECENT_PAGES] = json.toString()
        }
    }

    suspend fun saveChecklist(items: List<ChecklistItem>) {
        val json = JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("category", item.category)
                        put("label", item.label)
                        put("isChecked", item.isChecked)
                        put("isCustom", item.isCustom)
                    }
                )
            }
        }
        context.motifitiDataStore.edit { prefs ->
            prefs[Keys.CHECKLIST_ITEMS] = json.toString()
        }
    }

    suspend fun setDarkThemeOverride(enabled: Boolean) {
        context.motifitiDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME_ENABLED] = enabled
        }
    }

    private fun decodeSavedListings(raw: String?): List<SavedListing> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            SavedListing(
                                id = obj.optString("id", url),
                                title = obj.optString("title", MotifitiConstants.DISPLAY_DOMAIN),
                                url = url,
                                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeVisitedPages(raw: String?): List<VisitedPage> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            VisitedPage(
                                url = url,
                                title = obj.optString("title", MotifitiConstants.DISPLAY_DOMAIN),
                                visitedAtMillis = obj.optLong("visitedAtMillis", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeChecklist(raw: String?): List<ChecklistItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val label = obj.optString("label")
                    if (label.isNotBlank()) {
                        add(
                            ChecklistItem(
                                id = obj.optString("id", "item_$i"),
                                category = obj.optString("category", "Custom"),
                                label = label,
                                isChecked = obj.optBoolean("isChecked", false),
                                isCustom = obj.optBoolean("isCustom", false),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
