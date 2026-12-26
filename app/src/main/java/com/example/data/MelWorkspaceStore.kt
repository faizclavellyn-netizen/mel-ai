package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

val WORKSPACE_FOLDERS = listOf("Coding", "Belajar", "Kerja", "Ide")

data class FavoriteMessageItem(
    val messageId: String,
    val convId: String,
    val convTitle: String,
    val snippet: String,
    val savedAtMs: Long
)

data class WorkspaceMemorySnapshot(
    val folders: Map<String, String> = emptyMap(),
    val favorites: List<FavoriteMessageItem> = emptyList(),
    val summaries: Map<String, String> = emptyMap()
)

object MelWorkspaceStore {
    private const val PREFS_PREFIX = "mel_workspace_store_"
    private const val KEY_FOLDERS = "folders_json"
    private const val KEY_FAVORITES = "favorites_json"
    private const val KEY_SUMMARIES = "summaries_json"
    private const val MAX_FAVORITES = 80
    private const val MAX_SUMMARIES = 60

    private fun prefs(context: Context, userId: String) =
        context.getSharedPreferences(PREFS_PREFIX + userId.take(40), Context.MODE_PRIVATE)

    fun load(context: Context, userId: String): WorkspaceMemorySnapshot {
        val p = prefs(context, userId)
        val folders = parseStringMap(p.getString(KEY_FOLDERS, null))
        val summaries = parseStringMap(p.getString(KEY_SUMMARIES, null))
        val favorites = parseFavorites(p.getString(KEY_FAVORITES, null))
        return WorkspaceMemorySnapshot(
            folders = folders,
            favorites = favorites,
            summaries = summaries
        )
    }

    fun saveFolders(context: Context, userId: String, folders: Map<String, String>) {
        val obj = JSONObject()
        folders.forEach { (convId, folder) ->
            if (convId.isNotBlank() && folder.isNotBlank()) {
                obj.put(convId, folder)
            }
        }
        prefs(context, userId).edit().putString(KEY_FOLDERS, obj.toString()).apply()
    }

    fun saveFavorites(context: Context, userId: String, favorites: List<FavoriteMessageItem>) {
        val arr = JSONArray()
        favorites.take(MAX_FAVORITES).forEach { fav ->
            val obj = JSONObject()
                .put("messageId", fav.messageId)
                .put("convId", fav.convId)
                .put("convTitle", fav.convTitle.take(120))
                .put("snippet", fav.snippet.take(260))
                .put("savedAtMs", fav.savedAtMs)
            arr.put(obj)
        }
        prefs(context, userId).edit().putString(KEY_FAVORITES, arr.toString()).apply()
    }

    fun saveSummaries(context: Context, userId: String, summaries: Map<String, String>) {
        val obj = JSONObject()
        summaries.entries.toList().takeLast(MAX_SUMMARIES).forEach { (convId, summary) ->
            if (convId.isNotBlank() && summary.isNotBlank()) {
                obj.put(convId, summary.take(1200))
            }
        }
        prefs(context, userId).edit().putString(KEY_SUMMARIES, obj.toString()).apply()
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key)
                if (key.isNotBlank() && value.isNotBlank()) {
                    result[key] = value
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun parseFavorites(raw: String?): List<FavoriteMessageItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val messageId = obj.optString("messageId")
                    val convId = obj.optString("convId")
                    if (messageId.isBlank() || convId.isBlank()) continue
                    add(
                        FavoriteMessageItem(
                            messageId = messageId,
                            convId = convId,
                            convTitle = obj.optString("convTitle", "Percakapan"),
                            snippet = obj.optString("snippet", ""),
                            savedAtMs = obj.optLong("savedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
