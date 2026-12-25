package com.example

import com.example.data.model.BanglaInputMode
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PresetThemes
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.ime.KeyboardLayouts
import com.example.ime.KeyboardMode
import com.example.ime.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TyporaEngineUnitTest {

    private val engine = SuggestionEngine()

    @Test
    fun `all 10 preset themes exist and default is iPhone Liquid Glass`() {
        assertEquals(10, PresetThemes.all.size)
        assertEquals("iPhone Liquid Glass", PresetThemes.all.first().name)
        assertEquals(PresetThemes.DEFAULT_THEME_ID, PresetThemes.all.first().id)
    }

    @Test
    fun `theme json export and import round trip preserves visual properties`() {
        val original = PresetThemes.all.first { it.id == "neon_cyber" }
        val json = original.toJson()
        val parsed = ThemeEntity.fromJson(json, "custom_imported_1")
        assertNotNull(parsed)
        assertEquals(original.name, parsed?.name)
        assertEquals(original.blurIntensity, parsed?.blurIntensity)
        assertEquals(original.keyTransparency, parsed?.keyTransparency)
        assertEquals(original.accentKeyColorHex, parsed?.accentKeyColorHex)
        assertEquals(false, parsed?.isBuiltIn)
    }

    @Test
    fun `english suggestion auto correction and shortcut expansion work`() {
        val shortcuts = listOf(ShortcutEntity(trigger = "omw", expansion = "On my way!"))
        val sug = engine.suggest(
            currentWord = "omw",
            previousWord = "",
            language = KeyboardLanguage.ENGLISH,
            banglaMode = BanglaInputMode.PROBHAT,
            customWords = emptyList(),
            shortcuts = shortcuts,
            enableNextWord = true,
            enableAutoCorrect = true
        )
        assertEquals("On my way!", sug.first())

        val fixed = engine.bestAutoCorrection("hellp", KeyboardLanguage.ENGLISH, emptyList())
        assertEquals("hello", fixed)
    }

    @Test
    fun `bangla phonetic transliteration returns bangla unicode`() {
        val sug = engine.suggest(
            currentWord = "bangla",
            previousWord = "",
            language = KeyboardLanguage.BANGLA,
            banglaMode = BanglaInputMode.PHONETIC,
            customWords = emptyList(),
            shortcuts = emptyList(),
            enableNextWord = true,
            enableAutoCorrect = true
        )
        assertTrue(sug.contains("বাংলা"))
    }

    @Test
    fun `bangla direct layout contains bangla unicode characters`() {
        val rows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.BANGLA,
            banglaMode = BanglaInputMode.PROBHAT,
            mode = KeyboardMode.ALPHA,
            isShifted = false,
            isCapsLock = false,
            includeNumberRow = false,
            enterLabel = "↵"
        )
        val hasBangla = rows.flatten().any { spec -> spec.label.any { it in '\u0980'..'\u09FF' } }
        assertTrue(hasBangla)
    }

    @Test
    fun `swipe decoder resolves common word from visited keys`() {
        val decoded = engine.decodeSwipe(
            visitedKeys = listOf('h', 'e', 'l', 'o'),
            language = KeyboardLanguage.ENGLISH,
            customWords = emptyList()
        )
        assertEquals("hello", decoded)
    }

    @Test
    fun `avro phonetic converts common banglish conjuncts case sensitive letters and digits`() {
        assertEquals("অভ্র", engine.avroConvert("avro"))
        assertEquals("আমি", engine.avroConvert("ami"))
        assertEquals("কেমন", engine.avroConvert("kemon"))
        assertEquals("ভালোবাসা", engine.avroConvert("bhalobasha"))
        assertEquals("বাংলাদেশ", engine.avroConvert("bangladesh"))
        assertEquals("প্রশ্ন", engine.avroConvert("proshno"))
        assertEquals("ট", com.example.ime.AvroPhoneticEngine.transliterate("T"))
        assertEquals("ড", com.example.ime.AvroPhoneticEngine.transliterate("D"))
        assertEquals("ষ", com.example.ime.AvroPhoneticEngine.transliterate("Sh"))
        assertEquals("১২৩", com.example.ime.AvroPhoneticEngine.transliterate("123"))
    }

    @Test
    fun `emoji catalog contains 9 deduplicated categories with maximum coverage`() {
        val cats = KeyboardLayouts.emojiCategories
        assertEquals(9, cats.size)
        val total = cats.sumOf { it.emojis.size }
        assertTrue("Expected at least 1400 emojis, got $total", total >= 1400)
        cats.forEach { cat ->
            assertEquals("Duplicate emojis found in ${cat.label}", cat.emojis.size, cat.emojis.distinct().size)
            assertTrue("Empty string found in ${cat.label}", cat.emojis.none { it.isBlank() })
        }
        assertTrue(cats.any { it.emojis.contains("🇧🇩") })
    }
}
