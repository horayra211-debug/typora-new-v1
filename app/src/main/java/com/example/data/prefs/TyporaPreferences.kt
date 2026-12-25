package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BanglaInputMode
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PresetThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.typoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "typora_prefs")

data class TyporaSettings(
    val activeThemeId: String = PresetThemes.DEFAULT_THEME_ID,
    val onboardingCompleted: Boolean = false,
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val banglaMode: BanglaInputMode = BanglaInputMode.PHONETIC,
    val autoCorrect: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val nextWordPrediction: Boolean = true,
    val autoCapitalization: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val swipeTypingEnabled: Boolean = true,
    val numberRowEnabled: Boolean = false,
    val keySoundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val hapticStrength: Float = 0.6f,
    val keyHeightScale: Float = 1.0f,
    val keySpacingOverrideDp: Float = 0f, // 0 = use theme value
    val keyFontScale: Float = 1.0f,
    val clipboardEnabled: Boolean = true,
    val incognitoMode: Boolean = false
)

class TyporaPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")
        val BANGLA_MODE = stringPreferencesKey("bangla_mode")
        val AUTO_CORRECT = booleanPreferencesKey("auto_correct")
        val SUGGESTIONS = booleanPreferencesKey("suggestions")
        val NEXT_WORD = booleanPreferencesKey("next_word")
        val AUTO_CAP = booleanPreferencesKey("auto_cap")
        val DOUBLE_SPACE = booleanPreferencesKey("double_space_period")
        val SWIPE_TYPING = booleanPreferencesKey("swipe_typing")
        val NUMBER_ROW = booleanPreferencesKey("number_row")
        val KEY_SOUND = booleanPreferencesKey("key_sound")
        val HAPTIC = booleanPreferencesKey("haptic")
        val HAPTIC_STRENGTH = floatPreferencesKey("haptic_strength")
        val KEY_HEIGHT_SCALE = floatPreferencesKey("key_height_scale")
        val KEY_SPACING_OVERRIDE = floatPreferencesKey("key_spacing_override")
        val KEY_FONT_SCALE = floatPreferencesKey("key_font_scale")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
    }

    val settingsFlow: Flow<TyporaSettings> = context.typoraDataStore.data.map { p ->
        val langCode = p[Keys.ACTIVE_LANGUAGE] ?: KeyboardLanguage.ENGLISH.code
        val banglaModeName = p[Keys.BANGLA_MODE] ?: BanglaInputMode.PHONETIC.name
        TyporaSettings(
            activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: PresetThemes.DEFAULT_THEME_ID,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            activeLanguage = KeyboardLanguage.entries.find { it.code == langCode } ?: KeyboardLanguage.ENGLISH,
            banglaMode = runCatching { BanglaInputMode.valueOf(banglaModeName) }.getOrDefault(BanglaInputMode.PHONETIC),
            autoCorrect = p[Keys.AUTO_CORRECT] ?: true,
            suggestionsEnabled = p[Keys.SUGGESTIONS] ?: true,
            nextWordPrediction = p[Keys.NEXT_WORD] ?: true,
            autoCapitalization = p[Keys.AUTO_CAP] ?: true,
            doubleSpacePeriod = p[Keys.DOUBLE_SPACE] ?: true,
            swipeTypingEnabled = p[Keys.SWIPE_TYPING] ?: true,
            numberRowEnabled = p[Keys.NUMBER_ROW] ?: false,
            keySoundEnabled = p[Keys.KEY_SOUND] ?: false,
            hapticEnabled = p[Keys.HAPTIC] ?: true,
            hapticStrength = p[Keys.HAPTIC_STRENGTH] ?: 0.6f,
            keyHeightScale = p[Keys.KEY_HEIGHT_SCALE] ?: 1.0f,
            keySpacingOverrideDp = p[Keys.KEY_SPACING_OVERRIDE] ?: 0f,
            keyFontScale = p[Keys.KEY_FONT_SCALE] ?: 1.0f,
            clipboardEnabled = p[Keys.CLIPBOARD_ENABLED] ?: true,
            incognitoMode = p[Keys.INCOGNITO_MODE] ?: false
        )
    }

    suspend fun update(transform: (TyporaSettings) -> TyporaSettings) {
        context.typoraDataStore.edit { p ->
            val current = TyporaSettings(
                activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: PresetThemes.DEFAULT_THEME_ID,
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                activeLanguage = KeyboardLanguage.entries.find {
                    it.code == (p[Keys.ACTIVE_LANGUAGE] ?: KeyboardLanguage.ENGLISH.code)
                } ?: KeyboardLanguage.ENGLISH,
                banglaMode = runCatching {
                    BanglaInputMode.valueOf(p[Keys.BANGLA_MODE] ?: BanglaInputMode.PHONETIC.name)
                }.getOrDefault(BanglaInputMode.PHONETIC),
                autoCorrect = p[Keys.AUTO_CORRECT] ?: true,
                suggestionsEnabled = p[Keys.SUGGESTIONS] ?: true,
                nextWordPrediction = p[Keys.NEXT_WORD] ?: true,
                autoCapitalization = p[Keys.AUTO_CAP] ?: true,
                doubleSpacePeriod = p[Keys.DOUBLE_SPACE] ?: true,
                swipeTypingEnabled = p[Keys.SWIPE_TYPING] ?: true,
                numberRowEnabled = p[Keys.NUMBER_ROW] ?: false,
                keySoundEnabled = p[Keys.KEY_SOUND] ?: false,
                hapticEnabled = p[Keys.HAPTIC] ?: true,
                hapticStrength = p[Keys.HAPTIC_STRENGTH] ?: 0.6f,
                keyHeightScale = p[Keys.KEY_HEIGHT_SCALE] ?: 1.0f,
                keySpacingOverrideDp = p[Keys.KEY_SPACING_OVERRIDE] ?: 0f,
                keyFontScale = p[Keys.KEY_FONT_SCALE] ?: 1.0f,
                clipboardEnabled = p[Keys.CLIPBOARD_ENABLED] ?: true,
                incognitoMode = p[Keys.INCOGNITO_MODE] ?: false
            )
            val next = transform(current)
            p[Keys.ACTIVE_THEME_ID] = next.activeThemeId
            p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            p[Keys.ACTIVE_LANGUAGE] = next.activeLanguage.code
            p[Keys.BANGLA_MODE] = next.banglaMode.name
            p[Keys.AUTO_CORRECT] = next.autoCorrect
            p[Keys.SUGGESTIONS] = next.suggestionsEnabled
            p[Keys.NEXT_WORD] = next.nextWordPrediction
            p[Keys.AUTO_CAP] = next.autoCapitalization
            p[Keys.DOUBLE_SPACE] = next.doubleSpacePeriod
            p[Keys.SWIPE_TYPING] = next.swipeTypingEnabled
            p[Keys.NUMBER_ROW] = next.numberRowEnabled
            p[Keys.KEY_SOUND] = next.keySoundEnabled
            p[Keys.HAPTIC] = next.hapticEnabled
            p[Keys.HAPTIC_STRENGTH] = next.hapticStrength
            p[Keys.KEY_HEIGHT_SCALE] = next.keyHeightScale
            p[Keys.KEY_SPACING_OVERRIDE] = next.keySpacingOverrideDp
            p[Keys.KEY_FONT_SCALE] = next.keyFontScale
            p[Keys.CLIPBOARD_ENABLED] = next.clipboardEnabled
            p[Keys.INCOGNITO_MODE] = next.incognitoMode
        }
    }
}
