package dev.rusteditor.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.rusteditor.app.core.project.ProjectTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class RecentProjectsStore(context: Context) {
    private val dataStore = context.applicationContext.rustDataStore

    val projects: Flow<List<RecentProject>> = dataStore.data.map { decode(it[KEY]) }

    /** Menambah atau memperbarui proyek dan menaruhnya paling atas. */
    suspend fun upsert(project: RecentProject) {
        dataStore.edit { prefs ->
            val rest = decode(prefs[KEY]).filterNot { it.path == project.path }
            prefs[KEY] = encode((listOf(project) + rest).take(MAX_ITEMS))
        }
    }

    suspend fun remove(path: String) {
        dataStore.edit { prefs ->
            prefs[KEY] = encode(decode(prefs[KEY]).filterNot { it.path == path })
        }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(KEY) }
    }

    private companion object {
        val KEY = stringPreferencesKey("recent_projects")
        const val MAX_ITEMS = 50

        fun encode(list: List<RecentProject>): String {
            val array = JSONArray()
            for (p in list) {
                array.put(
                    JSONObject()
                        .put("name", p.name)
                        .put("path", p.path)
                        .put("lastOpened", p.lastOpened)
                        .put("template", p.template?.id ?: JSONObject.NULL)
                )
            }
            return array.toString()
        }

        fun decode(raw: String?): List<RecentProject> {
            if (raw.isNullOrEmpty()) return emptyList()
            return try {
                val array = JSONArray(raw)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    RecentProject(
                        name = o.getString("name"),
                        path = o.getString("path"),
                        lastOpened = o.getLong("lastOpened"),
                        template = if (o.isNull("template")) null
                        else ProjectTemplate.fromId(o.getString("template"))
                    )
                }
            } catch (e: JSONException) {
                emptyList()
            }
        }
    }
}