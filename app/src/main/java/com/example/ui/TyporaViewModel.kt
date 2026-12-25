package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.TyporaContainer
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PresetThemes
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

class TyporaViewModel(
    private val appContext: Context,
    private val container: TyporaContainer
) : ViewModel() {

    private val repo = container.repository
    val suggestionEngine = container.suggestionEngine

    val settings: StateFlow<TyporaSettings> = repo.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), TyporaSettings()
    )

    val themes: StateFlow<List<ThemeEntity>> = repo.themesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), PresetThemes.all
    )

    val activeTheme: StateFlow<ThemeEntity> = repo.activeThemeFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), PresetThemes.all.first()
    )

    val clipboardItems: StateFlow<List<ClipboardEntity>> = repo.clipboardFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val dictionaryWords: StateFlow<List<DictionaryWordEntity>> = repo.dictionaryFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val shortcuts: StateFlow<List<ShortcutEntity>> = repo.shortcutsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _imeStatus = MutableStateFlow(readImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _studioDraft = MutableStateFlow<ThemeEntity?>(null)
    val studioDraft: StateFlow<ThemeEntity?> = _studioDraft.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun refreshImeStatus() {
        _imeStatus.value = readImeStatus()
    }

    private fun readImeStatus(): ImeStatus {
        return runCatching {
            val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            val pkg = appContext.packageName
            val enabled = imm.enabledInputMethodList.any { it.packageName == pkg }
            val defaultIme = Settings.Secure.getString(
                appContext.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
            val selected = defaultIme.startsWith("$pkg/")
            ImeStatus(isEnabled = enabled, isSelected = selected)
        }.getOrDefault(ImeStatus())
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.updateSettings { it.copy(onboardingCompleted = true) }
        }
    }

    fun updateSettings(transform: (TyporaSettings) -> TyporaSettings) {
        viewModelScope.launch {
            repo.updateSettings(transform)
        }
    }

    fun selectTheme(themeId: String, announce: Boolean = true) {
        viewModelScope.launch {
            repo.selectTheme(themeId)
            if (announce) {
                val found = themes.value.find { it.id == themeId }
                if (found != null) _statusMessage.value = "Applied ${found.name}"
            }
        }
    }

    fun openThemeInStudio(theme: ThemeEntity) {
        _studioDraft.value = theme
    }

    fun ensureStudioDraft() {
        if (_studioDraft.value == null) {
            _studioDraft.value = activeTheme.value
        }
    }

    fun updateStudioDraft(transform: (ThemeEntity) -> ThemeEntity) {
        val current = _studioDraft.value ?: activeTheme.value
        _studioDraft.value = transform(current)
    }

    fun saveStudioDraft(applyImmediately: Boolean = true) {
        val draft = _studioDraft.value ?: return
        viewModelScope.launch {
            repo.saveTheme(draft)
            if (applyImmediately) repo.selectTheme(draft.id)
            _statusMessage.value = "Saved & applied ${draft.name}"
        }
    }

    fun saveStudioDraftAsNew(newName: String) {
        val draft = _studioDraft.value ?: activeTheme.value
        viewModelScope.launch {
            val created = repo.createCustomThemeFrom(draft, newName)
            _studioDraft.value = created
            repo.selectTheme(created.id)
            _statusMessage.value = "Created ${created.name}"
        }
    }

    fun resetStudioDraft() {
        val draft = _studioDraft.value ?: return
        val preset = PresetThemes.all.find { it.id == draft.id }
        viewModelScope.launch {
            if (preset != null) {
                _studioDraft.value = preset
                repo.resetBuiltInTheme(preset.id)
                _statusMessage.value = "Reset ${preset.name} to defaults"
            } else {
                val fallback = PresetThemes.all.first().copy(id = draft.id, name = draft.name, isBuiltIn = false)
                _studioDraft.value = fallback
                repo.saveTheme(fallback)
                _statusMessage.value = "Reset custom theme"
            }
        }
    }

    fun duplicateTheme(theme: ThemeEntity) {
        viewModelScope.launch {
            val copy = repo.createCustomThemeFrom(theme, "${theme.name} Copy")
            _statusMessage.value = "Duplicated as ${copy.name}"
        }
    }

    fun renameTheme(id: String, newName: String) {
        viewModelScope.launch {
            repo.renameTheme(id, newName)
            _studioDraft.value?.takeIf { it.id == id }?.let { _studioDraft.value = it.copy(name = newName) }
            _statusMessage.value = "Renamed theme"
        }
    }

    fun deleteCustomTheme(id: String) {
        viewModelScope.launch {
            repo.deleteCustomTheme(id)
            _statusMessage.value = "Deleted custom theme"
        }
    }

    fun importThemeJson(raw: String) {
        viewModelScope.launch {
            val imported = repo.importThemeJson(raw)
            if (imported != null) {
                repo.selectTheme(imported.id)
                _statusMessage.value = "Imported ${imported.name}"
            } else {
                _statusMessage.value = "Invalid theme JSON"
            }
        }
    }

    fun importBackgroundFromPicker(uri: Uri) {
        viewModelScope.launch {
            val key = repo.importBackgroundImage(uri)
            if (key != null) {
                updateStudioDraft {
                    it.copy(
                        backgroundType = com.example.data.model.BackgroundType.IMAGE.name,
                        backgroundImageKey = key
                    )
                }
                _statusMessage.value = "Custom background image loaded"
            } else {
                _statusMessage.value = "Could not load selected image"
            }
        }
    }

    fun addDictionaryWord(word: String, language: KeyboardLanguage) {
        viewModelScope.launch {
            repo.addDictionaryWord(word, language)
            _statusMessage.value = "Added \"$word\" to dictionary"
        }
    }

    fun deleteDictionaryWord(id: Long) {
        viewModelScope.launch { repo.deleteDictionaryWord(id) }
    }

    fun addShortcut(trigger: String, expansion: String, language: KeyboardLanguage) {
        viewModelScope.launch {
            repo.addShortcut(trigger, expansion, language)
            _statusMessage.value = "Added shortcut \"$trigger\""
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch { repo.deleteShortcut(id) }
    }

    fun addClipboardSample(text: String) {
        viewModelScope.launch { repo.addClipboardItem(text) }
    }

    fun togglePinClipboard(item: ClipboardEntity) {
        viewModelScope.launch { repo.togglePinClipboard(item.id, !item.isPinned) }
    }

    fun deleteClipboard(id: Long) {
        viewModelScope.launch { repo.deleteClipboard(id) }
    }

    fun clearClipboardHistory(includePinned: Boolean) {
        viewModelScope.launch {
            repo.clearClipboardHistory(includePinned)
            _statusMessage.value = "Clipboard history cleared"
        }
    }

    class Factory(
        private val context: Context,
        private val container: TyporaContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TyporaViewModel(context.applicationContext, container) as T
        }
    }
}
