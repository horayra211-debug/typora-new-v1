package com.example.data.repo

import android.content.Context
import android.net.Uri
import com.example.data.db.TyporaDatabase
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PresetThemes
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaPreferences
import com.example.data.prefs.TyporaSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class TyporaRepository(
    private val context: Context,
    private val db: TyporaDatabase,
    private val prefs: TyporaPreferences
) {
    val settingsFlow: Flow<TyporaSettings> = prefs.settingsFlow
    val themesFlow: Flow<List<ThemeEntity>> = db.themeDao().observeAll()
    val clipboardFlow: Flow<List<ClipboardEntity>> = db.clipboardDao().observeAll()
    val dictionaryFlow: Flow<List<DictionaryWordEntity>> = db.dictionaryDao().observeAll()
    val shortcutsFlow: Flow<List<ShortcutEntity>> = db.shortcutDao().observeAll()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeThemeFlow: Flow<ThemeEntity> = settingsFlow
        .map { it.activeThemeId }
        .flatMapLatest { themeId ->
            db.themeDao().observeById(themeId).map { found ->
                found ?: PresetThemes.all.first()
            }
        }

    suspend fun initialize() = withContext(Dispatchers.IO) {
        db.ensureSeeded()
    }

    suspend fun updateSettings(transform: (TyporaSettings) -> TyporaSettings) {
        prefs.update(transform)
    }

    suspend fun selectTheme(themeId: String) {
        prefs.update { it.copy(activeThemeId = themeId) }
    }

    suspend fun saveTheme(theme: ThemeEntity) = withContext(Dispatchers.IO) {
        db.themeDao().upsert(theme.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun createCustomThemeFrom(base: ThemeEntity, newName: String): ThemeEntity =
        withContext(Dispatchers.IO) {
            val created = base.copy(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = newName.trim().ifBlank { "Custom Glass" },
                isBuiltIn = false,
                updatedAt = System.currentTimeMillis()
            )
            db.themeDao().upsert(created)
            created
        }

    suspend fun renameTheme(id: String, newName: String) = withContext(Dispatchers.IO) {
        val current = db.themeDao().getById(id) ?: return@withContext
        db.themeDao().update(current.copy(name = newName.trim().ifBlank { current.name }, updatedAt = System.currentTimeMillis()))
    }

    suspend fun resetBuiltInTheme(id: String) = withContext(Dispatchers.IO) {
        val original = PresetThemes.all.find { it.id == id } ?: return@withContext
        db.themeDao().upsert(original.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCustomTheme(id: String) = withContext(Dispatchers.IO) {
        val current = db.themeDao().getById(id) ?: return@withContext
        if (current.isBuiltIn) return@withContext
        db.themeDao().deleteCustomById(id)
        // If active theme was deleted, fall back to default
        prefs.update {
            if (it.activeThemeId == id) it.copy(activeThemeId = PresetThemes.DEFAULT_THEME_ID) else it
        }
    }

    suspend fun importThemeJson(json: String): ThemeEntity? = withContext(Dispatchers.IO) {
        val parsed = ThemeEntity.fromJson(json, "imported_${UUID.randomUUID().toString().take(8)}")
            ?: return@withContext null
        db.themeDao().upsert(parsed)
        parsed
    }

    /** Copies a Photo Picker URI into app-internal storage so the IME can always load it without storage permissions. */
    suspend fun importBackgroundImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
            val outFile = File(dir, "bg_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null
            "file:${outFile.absolutePath}"
        }.getOrNull()
    }

    suspend fun addClipboardItem(raw: String) = withContext(Dispatchers.IO) {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.length > 2000) return@withContext
        val existing = db.clipboardDao().findByContent(clean)
        if (existing != null) {
            db.clipboardDao().insert(existing.copy(timestamp = System.currentTimeMillis()))
        } else {
            db.clipboardDao().insert(ClipboardEntity(content = clean, timestamp = System.currentTimeMillis()))
            db.clipboardDao().trimOld()
        }
    }

    suspend fun togglePinClipboard(id: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        db.clipboardDao().setPinned(id, pinned)
    }

    suspend fun deleteClipboard(id: Long) = withContext(Dispatchers.IO) {
        db.clipboardDao().deleteById(id)
    }

    suspend fun clearClipboardHistory(includePinned: Boolean = false) = withContext(Dispatchers.IO) {
        if (includePinned) db.clipboardDao().clearAll() else db.clipboardDao().clearUnpinned()
    }

    suspend fun addDictionaryWord(word: String, language: KeyboardLanguage) = withContext(Dispatchers.IO) {
        val trimmed = word.trim()
        if (trimmed.length < 2) return@withContext
        db.dictionaryDao().insert(
            DictionaryWordEntity(word = trimmed, language = language.code, frequency = 60)
        )
    }

    suspend fun deleteDictionaryWord(id: Long) = withContext(Dispatchers.IO) {
        db.dictionaryDao().deleteById(id)
    }

    suspend fun addShortcut(trigger: String, expansion: String, language: KeyboardLanguage) =
        withContext(Dispatchers.IO) {
            val t = trigger.trim().lowercase()
            val e = expansion.trim()
            if (t.isEmpty() || e.isEmpty()) return@withContext
            db.shortcutDao().insert(ShortcutEntity(trigger = t, expansion = e, language = language.code))
        }

    suspend fun deleteShortcut(id: Long) = withContext(Dispatchers.IO) {
        db.shortcutDao().deleteById(id)
    }
}
