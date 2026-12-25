package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONObject

enum class BackgroundType {
    SOLID,
    GRADIENT,
    IMAGE,
    TRANSPARENT
}

enum class KeyShape {
    ROUNDED,
    PILL,
    SQUIRCLE,
    SOFT_RECT
}

enum class KeyboardLanguage(val code: String, val label: String, val shortLabel: String) {
    ENGLISH("en", "English (US)", "EN"),
    BANGLA("bn", "বাংলা (Bangla)", "বাং")
}

enum class BanglaInputMode(val label: String, val shortTag: String) {
    PHONETIC("অভ্র ফোনেটিক (Avro)", "অভ্র"),
    PROBHAT("বাংলা ইউনিকোড (Probhat)", "বাং")
}

@Entity(tableName = "themes")
data class ThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val backgroundType: String = BackgroundType.GRADIENT.name,
    val backgroundColorHex: Long = 0xFFDCE7F7L,
    val gradientStartHex: Long = 0xFFD9E8FFL,
    val gradientEndHex: Long = 0xFFF2E6FFL,
    val gradientAngleDeg: Float = 135f,
    val backgroundImageKey: String? = null,
    val backgroundOpacity: Float = 0.90f,
    val backgroundBrightness: Float = 1.0f,
    val keyColorHex: Long = 0xFFFFFFFFL,
    val specialKeyColorHex: Long = 0xFFCFE0F7L,
    val accentKeyColorHex: Long = 0xFF0A84FFL,
    val keyTextColorHex: Long = 0xFF14213DL,
    val specialKeyTextColorHex: Long = 0xFF1D3557L,
    val keyBorderColorHex: Long = 0xFFFFFFFFL,
    val keyTransparency: Float = 0.42f,
    val keyShadowIntensity: Float = 0.28f,
    val keyCornerRadiusDp: Float = 11f,
    val keySpacingDp: Float = 5.5f,
    val keyboardHeightDp: Float = 268f,
    val blurIntensity: Float = 0.72f,
    val frostedIntensity: Float = 0.65f,
    val borderGlow: Float = 0.55f,
    val keyShape: String = KeyShape.ROUNDED.name,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val bgType: BackgroundType
        get() = runCatching { BackgroundType.valueOf(backgroundType) }.getOrDefault(BackgroundType.GRADIENT)

    val shape: KeyShape
        get() = runCatching { KeyShape.valueOf(keyShape) }.getOrDefault(KeyShape.ROUNDED)

    fun isDarkTheme(): Boolean {
        val c = when (bgType) {
            BackgroundType.SOLID -> backgroundColorHex
            BackgroundType.TRANSPARENT -> keyColorHex
            else -> gradientStartHex
        }.toInt()
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        return luminance < 0.45
    }

    fun toJson(): String {
        val json = JSONObject()
        json.put("schema", 1)
        json.put("name", name)
        json.put("backgroundType", backgroundType)
        json.put("backgroundColorHex", backgroundColorHex)
        json.put("gradientStartHex", gradientStartHex)
        json.put("gradientEndHex", gradientEndHex)
        json.put("gradientAngleDeg", gradientAngleDeg.toDouble())
        json.put("backgroundImageKey", backgroundImageKey ?: JSONObject.NULL)
        json.put("backgroundOpacity", backgroundOpacity.toDouble())
        json.put("backgroundBrightness", backgroundBrightness.toDouble())
        json.put("keyColorHex", keyColorHex)
        json.put("specialKeyColorHex", specialKeyColorHex)
        json.put("accentKeyColorHex", accentKeyColorHex)
        json.put("keyTextColorHex", keyTextColorHex)
        json.put("specialKeyTextColorHex", specialKeyTextColorHex)
        json.put("keyBorderColorHex", keyBorderColorHex)
        json.put("keyTransparency", keyTransparency.toDouble())
        json.put("keyShadowIntensity", keyShadowIntensity.toDouble())
        json.put("keyCornerRadiusDp", keyCornerRadiusDp.toDouble())
        json.put("keySpacingDp", keySpacingDp.toDouble())
        json.put("keyboardHeightDp", keyboardHeightDp.toDouble())
        json.put("blurIntensity", blurIntensity.toDouble())
        json.put("frostedIntensity", frostedIntensity.toDouble())
        json.put("borderGlow", borderGlow.toDouble())
        json.put("keyShape", keyShape)
        return json.toString(2)
    }

    companion object {
        fun fromJson(raw: String, newId: String): ThemeEntity? {
            return runCatching {
                val json = JSONObject(raw)
                val imgVal = if (json.isNull("backgroundImageKey")) null else json.optString("backgroundImageKey").ifBlank { null }
                // Reject external file paths or unexpected schemes during import
                val safeImg = if (imgVal != null && imgVal.startsWith("drawable:")) imgVal else null
                ThemeEntity(
                    id = newId,
                    name = json.optString("name", "Imported Theme").take(40).ifBlank { "Imported Theme" },
                    isBuiltIn = false,
                    backgroundType = json.optString("backgroundType", BackgroundType.GRADIENT.name)
                        .takeIf { v -> BackgroundType.entries.any { it.name == v } } ?: BackgroundType.GRADIENT.name,
                    backgroundColorHex = json.optLong("backgroundColorHex", 0xFFDCE7F7L),
                    gradientStartHex = json.optLong("gradientStartHex", 0xFFD9E8FFL),
                    gradientEndHex = json.optLong("gradientEndHex", 0xFFF2E6FFL),
                    gradientAngleDeg = json.optDouble("gradientAngleDeg", 135.0).toFloat().coerceIn(0f, 360f),
                    backgroundImageKey = safeImg,
                    backgroundOpacity = json.optDouble("backgroundOpacity", 0.90).toFloat().coerceIn(0.1f, 1f),
                    backgroundBrightness = json.optDouble("backgroundBrightness", 1.0).toFloat().coerceIn(0.4f, 1.5f),
                    keyColorHex = json.optLong("keyColorHex", 0xFFFFFFFFL),
                    specialKeyColorHex = json.optLong("specialKeyColorHex", 0xFFCFE0F7L),
                    accentKeyColorHex = json.optLong("accentKeyColorHex", 0xFF0A84FFL),
                    keyTextColorHex = json.optLong("keyTextColorHex", 0xFF14213DL),
                    specialKeyTextColorHex = json.optLong("specialKeyTextColorHex", 0xFF1D3557L),
                    keyBorderColorHex = json.optLong("keyBorderColorHex", 0xFFFFFFFFL),
                    keyTransparency = json.optDouble("keyTransparency", 0.42).toFloat().coerceIn(0f, 0.92f),
                    keyShadowIntensity = json.optDouble("keyShadowIntensity", 0.28).toFloat().coerceIn(0f, 1f),
                    keyCornerRadiusDp = json.optDouble("keyCornerRadiusDp", 11.0).toFloat().coerceIn(2f, 24f),
                    keySpacingDp = json.optDouble("keySpacingDp", 5.5).toFloat().coerceIn(2f, 12f),
                    keyboardHeightDp = json.optDouble("keyboardHeightDp", 268.0).toFloat().coerceIn(210f, 340f),
                    blurIntensity = json.optDouble("blurIntensity", 0.72).toFloat().coerceIn(0f, 1f),
                    frostedIntensity = json.optDouble("frostedIntensity", 0.65).toFloat().coerceIn(0f, 1f),
                    borderGlow = json.optDouble("borderGlow", 0.55).toFloat().coerceIn(0f, 1f),
                    keyShape = json.optString("keyShape", KeyShape.ROUNDED.name)
                        .takeIf { v -> KeyShape.entries.any { it.name == v } } ?: KeyShape.ROUNDED.name,
                    updatedAt = System.currentTimeMillis()
                )
            }.getOrNull()
        }
    }
}

@Entity(tableName = "clipboard_items")
data class ClipboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

@Entity(tableName = "dictionary_words")
data class DictionaryWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val language: String = KeyboardLanguage.ENGLISH.code,
    val frequency: Int = 10
)

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trigger: String,
    val expansion: String,
    val language: String = KeyboardLanguage.ENGLISH.code
)
