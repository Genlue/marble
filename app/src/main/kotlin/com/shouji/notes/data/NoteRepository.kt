package com.shouji.notes.data

import android.content.Context
import com.shouji.notes.core.HomeCopy
import com.shouji.notes.core.HomeCopyPresets
import com.shouji.notes.core.HomeLayout
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.core.isCoordinateLabel
import java.io.File
import java.io.FileOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class NotesDocument(
    val schema: Int = 1,
    val notes: List<Note> = emptyList(),
)

/** Single-file, atomic, purely local note store. */
class NoteRepository(context: Context) {
    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "notes.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }

    fun load(): List<Note> {
        if (!storeFile.exists()) return emptyList()
        return try {
            val decoded = json.decodeFromString<NotesDocument>(storeFile.readText(Charsets.UTF_8))
            decoded.notes
                .filter { it.id.isNotBlank() }
                .map { note -> if (isCoordinateLabel(note.locationName)) note.copy(locationName = null) else note }
                .let(NoteFeed::newestFirst)
        } catch (_: Throwable) {
            // Never destroy a damaged store silently: keep it aside for recovery.
            val quarantine = File(appContext.filesDir, "notes.corrupt.${System.currentTimeMillis()}.json")
            runCatching { storeFile.copyTo(quarantine, overwrite = true) }
            emptyList()
        }
    }

    fun save(notes: List<Note>) {
        val temp = File(appContext.filesDir, "notes.json.tmp")
        FileOutputStream(temp).use { out ->
            out.write(json.encodeToString(NotesDocument(notes = notes)).toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (!temp.renameTo(storeFile)) {
            // Windows/Android rename over an existing file is allowed, but keep a safe fallback.
            if (storeFile.exists()) storeFile.delete()
            if (!temp.renameTo(storeFile)) {
                temp.delete()
                throw IllegalStateException("手记保存失败")
            }
        }
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val BACKUP_FORMAT = "shouji-backup"
        const val BACKUP_VERSION = 1
        const val MAX_NOTES = 2000
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("shouji_settings", Context.MODE_PRIVATE)

    fun themeMode(): ThemeMode = runCatching {
        ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
    }.getOrDefault(ThemeMode.SYSTEM)

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    /** Returns null until the author customizes the home copy. Empty strings are valid. */
    fun homeCopy(): HomeCopy? {
        if (!prefs.contains(KEY_HOME_TITLE) && !prefs.contains(KEY_HOME_SUBTITLE)) return null
        return HomeCopy(
            title = prefs.getString(KEY_HOME_TITLE, null) ?: HomeCopyPresets.Default.title,
            subtitle = prefs.getString(KEY_HOME_SUBTITLE, null) ?: HomeCopyPresets.Default.subtitle,
        )
    }

    fun setHomeCopy(title: String, subtitle: String) {
        prefs.edit()
            .putString(KEY_HOME_TITLE, HomeCopyPresets.cleanTitle(title))
            .putString(KEY_HOME_SUBTITLE, HomeCopyPresets.cleanSubtitle(subtitle))
            .apply()
    }

    /** Home waterfall column count; 1, 2 or 3 columns, each with its own card rules. */
    fun homeColumns(): Int =
        HomeLayout.sanitizeColumns(prefs.getInt(KEY_HOME_COLUMNS, HomeLayout.DEFAULT_COLUMNS))

    fun setHomeColumns(columns: Int) {
        prefs.edit().putInt(KEY_HOME_COLUMNS, HomeLayout.sanitizeColumns(columns)).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_HOME_TITLE = "home_title"
        private const val KEY_HOME_SUBTITLE = "home_subtitle"
        private const val KEY_HOME_COLUMNS = "home_columns"
    }
}
