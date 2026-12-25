package com.example.ime

import com.example.data.model.BanglaInputMode
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import kotlin.math.abs
import kotlin.math.min

/**
 * Fully offline, privacy-first suggestion, auto-correction, next-word prediction,
 * shortcut expansion, Bangla phonetic transliteration, and swipe-typing decoder.
 */
class SuggestionEngine {

    private val englishWords = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I", "it", "for", "not", "on", "with",
        "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we", "say", "her",
        "she", "or", "an", "will", "my", "one", "all", "would", "there", "their", "what", "so", "up",
        "out", "if", "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time",
        "no", "just", "him", "know", "take", "people", "into", "year", "your", "good", "some", "could",
        "them", "see", "other", "than", "then", "now", "look", "only", "come", "its", "over", "think",
        "also", "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even",
        "new", "want", "because", "any", "these", "give", "day", "most", "us", "hello", "hey", "hi",
        "thanks", "thank", "please", "sorry", "great", "awesome", "amazing", "beautiful", "perfect",
        "nice", "cool", "love", "happy", "today", "tomorrow", "yesterday", "morning", "night", "evening",
        "afternoon", "week", "month", "ready", "home", "going", "coming", "doing", "making", "looking",
        "working", "feeling", "thinking", "talking", "typing", "message", "call", "text", "email",
        "phone", "app", "keyboard", "liquid", "glass", "theme", "color", "design", "style", "custom",
        "studio", "blur", "smooth", "fast", "clean", "privacy", "secure", "local", "settings", "language",
        "english", "bangla", "emoji", "clipboard", "photo", "music", "video", "friend", "family", "meeting",
        "schedule", "lunch", "dinner", "coffee", "water", "sleep", "travel", "music", "movie", "book",
        "story", "dream", "world", "life", "mind", "heart", "smile", "light", "dark", "blue", "purple",
        "white", "black", "ocean", "sunset", "crystal", "frost", "frosted", "neon", "cyber", "minimal",
        "transparent", "bright", "soft", "glow", "shadow", "border", "radius", "height", "space", "sound",
        "haptic", "swipe", "voice", "search", "share", "save", "reset", "delete", "create", "build",
        "project", "android", "kotlin", "compose", "system", "update", "version", "open", "close", "start",
        "stop", "help", "check", "find", "show", "send", "wait", "later", "soon", "always", "never",
        "maybe", "really", "very", "pretty", "quite", "already", "still", "again", "right", "left",
        "down", "before", "while", "where", "here", "every", "everything", "nothing", "something", "someone",
        "everyone", "nobody", "question", "answer", "problem", "solution", "idea", "plan", "result", "report",
        "name", "number", "place", "city", "country", "street", "house", "room", "school", "office",
        "money", "price", "order", "buy", "food", "tea", "weather", "rain", "sunny", "warm", "cold",
        "better", "best", "worse", "more", "less", "many", "much", "few", "little", "big", "small",
        "long", "short", "high", "low", "sure", "okay", "ok", "yes", "yeah", "nope", "true", "false",
        "please", "welcome", "congrats", "congratulations", "wonderful", "fantastic", "excellent",
        "definitely", "probably", "actually", "literally", "seriously", "especially", "remember",
        "understand", "believe", "agree", "disagree", "between", "through", "without", "within", "around",
        "against", "together", "forever", "moment", "minute", "second", "hour", "weekend", "birthday",
        "party", "celebrate", "surprise", "excited", "proud", "grateful", "blessed", "peace", "hope",
        "trust", "care", "kind", "smart", "strong", "brave", "calm", "quiet", "fresh", "sweet",
        "typora", "dhaka", "bangladesh", "please", "because", "different", "important", "available",
        "possible", "beautiful", "experience", "performance", "animation", "customization"
    ).distinct()

    private val banglaWords = listOf(
        "আমি", "তুমি", "আপনি", "আমরা", "তোমরা", "তারা", "সে", "তিনি", "এটা", "ওটা", "কি", "কী",
        "কেমন", "আছেন", "আছো", "আছি", "ভালো", "খুব", "অনেক", "ধন্যবাদ", "স্বাগতম", "মাফ", "দুঃখিত",
        "হ্যাঁ", "না", "আচ্ছা", "ঠিক", "আজ", "কাল", "এখন", "পরে", "কখন", "কোথায়", "কেন", "কিভাবে",
        "বাংলা", "বাংলাদেশ", "ঢাকা", "ভাষা", "কিবোর্ড", "সুন্দর", "দারুণ", "চমৎকার", "ভালোবাসা", "বন্ধু",
        "পরিবার", "বাড়ি", "কাজ", "সময়", "দিন", "রাত", "সকাল", "দুপুর", "বিকাল", "সন্ধ্যা", "জন্মদিন",
        "শুভ", "সকাল", "রাত্রি", "আসসালামু", "আলাইকুম", "ওয়ালাইকুম", "সালাম", "আলহামদুলিল্লাহ", "ইনশাআল্লাহ",
        "মাশাআল্লাহ", "দোয়া", "খবর", "কথা", "বলা", "করা", "যাওয়া", "আসা", "খাওয়া", "পড়া", "লেখা",
        "দেখা", "শোনা", "জানা", "বোঝা", "মনে", "করে", "হবে", "হয়েছে", "গেছে", "করছি", "করব", "যাব",
        "আসব", "একটু", "সবাই", "সব", "কিছু", "নতুন", "পুরাতন", "বড়", "ছোট", "দ্রুত", "সহজ", "নিরাপদ",
        "মেসেজ", "ফোন", "কল", "ছবি", "গান", "ভিডিও", "বই", "চা", "পানি", "খাবার", "বৃষ্টি", "আকাশ",
        "তাই", "তবে", "কিন্তু", "এবং", "অথবা", "যদি", "কারণ", "জন্য", "সাথে", "থেকে", "দিয়ে", "নিয়ে"
    ).distinct()

    private val phoneticMap = mapOf(
        "ami" to listOf("আমি", "আম"),
        "tumi" to listOf("তুমি"),
        "apni" to listOf("আপনি"),
        "amra" to listOf("আমরা"),
        "kemon" to listOf("কেমন"),
        "acho" to listOf("আছো"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "bhalo" to listOf("ভালো"),
        "valo" to listOf("ভালো"),
        "khub" to listOf("খুব"),
        "onek" to listOf("অনেক"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "dhonyobad" to listOf("ধন্যবাদ"),
        "bangla" to listOf("বাংলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "dhaka" to listOf("ঢাকা"),
        "sundor" to listOf("সুন্দর"),
        "shundor" to listOf("সুন্দর"),
        "darun" to listOf("দারুণ"),
        "bhalobasha" to listOf("ভালোবাসা"),
        "valobasha" to listOf("ভালোবাসা"),
        "bondhu" to listOf("বন্ধু"),
        "bari" to listOf("বাড়ি"),
        "kaj" to listOf("কাজ"),
        "somoy" to listOf("সময়"),
        "shomoy" to listOf("সময়"),
        "aj" to listOf("আজ"),
        "kal" to listOf("কাল"),
        "ekhon" to listOf("এখন"),
        "pore" to listOf("পরে"),
        "ki" to listOf("কি", "কী"),
        "keno" to listOf("কেন"),
        "kothay" to listOf("কোথায়"),
        "kibhabe" to listOf("কিভাবে"),
        "kivabe" to listOf("কিভাবে"),
        "haa" to listOf("হ্যাঁ"),
        "ha" to listOf("হ্যাঁ", "হা"),
        "na" to listOf("না"),
        "accha" to listOf("আচ্ছা"),
        "achha" to listOf("আচ্ছা"),
        "thik" to listOf("ঠিক"),
        "salam" to listOf("সালাম", "আসসালামু আলাইকুম"),
        "assalamu" to listOf("আসসালামু"),
        "alaikum" to listOf("আলাইকুম"),
        "alhamdulillah" to listOf("আলহামদুলিল্লাহ"),
        "inshallah" to listOf("ইনশাআল্লাহ"),
        "mashallah" to listOf("মাশাআল্লাহ"),
        "shuvo" to listOf("শুভ"),
        "sokal" to listOf("সকাল"),
        "shokal" to listOf("সকাল"),
        "rat" to listOf("রাত"),
        "raat" to listOf("রাত"),
        "din" to listOf("দিন"),
        "khobor" to listOf("খবর"),
        "kotha" to listOf("কথা"),
        "chai" to listOf("চাই", "চায়"),
        "cha" to listOf("চা"),
        "pani" to listOf("পানি"),
        "brishti" to listOf("বৃষ্টি"),
        "akash" to listOf("আকাশ"),
        "ektu" to listOf("একটু"),
        "sobai" to listOf("সবাই"),
        "shobai" to listOf("সবাই"),
        "notun" to listOf("নতুন"),
        "kintu" to listOf("কিন্তু"),
        "ebong" to listOf("এবং"),
        "jodi" to listOf("যদি"),
        "karon" to listOf("কারণ"),
        "jonno" to listOf("জন্য"),
        "sathe" to listOf("সাথে"),
        "shathe" to listOf("সাথে"),
        "theke" to listOf("থেকে"),
        "kore" to listOf("করে"),
        "korchi" to listOf("করছি"),
        "korbo" to listOf("করব"),
        "jabo" to listOf("যাব"),
        "asbo" to listOf("আসব"),
        "hobe" to listOf("হবে"),
        "hoyeche" to listOf("হয়েছে"),
        "toma" to listOf("তোমার"),
        "tomar" to listOf("তোমার"),
        "amar" to listOf("আমার"),
        "apnar" to listOf("আপনার"),
        "amader" to listOf("আমাদের"),
        "manush" to listOf("মানুষ"),
        "desh" to listOf("দেশ"),
        "baba" to listOf("বাবা"),
        "ma" to listOf("মা"),
        "maa" to listOf("মা"),
        "bhai" to listOf("ভাই"),
        "apu" to listOf("আপু")
    )

    private val englishNextWord = mapOf(
        "i" to listOf("am", "will", "love"),
        "you" to listOf("are", "can", "have"),
        "how" to listOf("are", "about", "is"),
        "are" to listOf("you", "we", "they"),
        "thank" to listOf("you", "so", "god"),
        "good" to listOf("morning", "night", "luck"),
        "on" to listOf("my", "the", "time"),
        "my" to listOf("way", "friend", "phone"),
        "have" to listOf("a", "to", "you"),
        "want" to listOf("to", "a", "some"),
        "going" to listOf("to", "home", "out"),
        "see" to listOf("you", "it", "the"),
        "love" to listOf("you", "this", "it"),
        "happy" to listOf("birthday", "to", "day"),
        "liquid" to listOf("glass", "theme", "ui"),
        "in" to listOf("the", "my", "a"),
        "for" to listOf("the", "you", "me"),
        "what" to listOf("is", "are", "about"),
        "do" to listOf("you", "not", "it"),
        "it" to listOf("is", "was", "looks")
    )

    private val banglaNextWord = mapOf(
        "আমি" to listOf("ভালো", "আছি", "যাব"),
        "তুমি" to listOf("কেমন", "কোথায়", "কি"),
        "আপনি" to listOf("কেমন", "কি", "কোথায়"),
        "কেমন" to listOf("আছো", "আছেন", "লাগছে"),
        "খুব" to listOf("ভালো", "সুন্দর", "দারুণ"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন"),
        "আসসালামু" to listOf("আলাইকুম"),
        "অনেক" to listOf("ধন্যবাদ", "ভালো", "সুন্দর"),
        "ভালো" to listOf("আছি", "থাকবেন", "লাগছে")
    )

    fun suggest(
        currentWord: String,
        previousWord: String,
        language: KeyboardLanguage,
        banglaMode: BanglaInputMode,
        customWords: List<DictionaryWordEntity>,
        shortcuts: List<ShortcutEntity>,
        enableNextWord: Boolean,
        enableAutoCorrect: Boolean,
        maxResults: Int = 3
    ): List<String> {
        val trimmed = currentWord.trim()
        val results = LinkedHashSet<String>()

        // 1. Check shortcuts first
        if (trimmed.isNotEmpty()) {
            val lower = trimmed.lowercase()
            shortcuts.firstOrNull { it.trigger.lowercase() == lower }?.let {
                results.add(it.expansion)
            }
        }

        // 2. Empty word → next-word prediction
        if (trimmed.isEmpty()) {
            if (!enableNextWord) return emptyList()
            val prevLower = previousWord.trim().lowercase()
            val map = if (language == KeyboardLanguage.BANGLA) banglaNextWord else englishNextWord
            val next = map[prevLower]
            if (next != null) {
                results.addAll(next)
            } else if (language == KeyboardLanguage.BANGLA) {
                results.addAll(listOf("আমি", "কেমন", "ধন্যবাদ"))
            } else {
                results.addAll(listOf("I", "The", "Thanks"))
            }
            return results.take(maxResults)
        }

        // 3. Bangla Avro Phonetic (অভ্র) mode
        if (language == KeyboardLanguage.BANGLA && banglaMode == BanglaInputMode.PHONETIC) {
            results.addAll(AvroPhoneticEngine.suggestionsFor(trimmed, maxResults))
            return results.take(maxResults)
        }

        // 4. Direct prefix matches from custom dictionary + built-in dictionary
        val lower = trimmed.lowercase()
        val langCustom = customWords
            .filter { it.language == language.code }
            .sortedByDescending { it.frequency }
            .map { it.word }
        val base = if (language == KeyboardLanguage.BANGLA) banglaWords else englishWords
        val combined = (langCustom + base).distinct()

        val exactMatch = combined.firstOrNull { it.lowercase() == lower }
        if (exactMatch != null) results.add(preserveCase(trimmed, exactMatch))

        combined.filter { it.lowercase().startsWith(lower) && it.lowercase() != lower }
            .take(maxResults)
            .forEach { results.add(preserveCase(trimmed, it)) }

        // 5. Fuzzy auto-correction (Levenshtein distance <= 2)
        if (enableAutoCorrect && trimmed.length >= 3 && results.size < maxResults) {
            val fuzzy = combined
                .asSequence()
                .filter { abs(it.length - trimmed.length) <= 2 }
                .map { it to levenshtein(lower, it.lowercase()) }
                .filter { it.second in 1..2 }
                .sortedBy { it.second }
                .take(2)
                .map { preserveCase(trimmed, it.first) }
            results.addAll(fuzzy)
        }

        if (results.isEmpty()) results.add(trimmed)
        return results.take(maxResults)
    }

    /** Exact shortcut expansion on Space or Enter. */
    fun findShortcutExpansion(word: String, shortcuts: List<ShortcutEntity>): String? {
        val lower = word.trim().lowercase()
        if (lower.isEmpty()) return null
        return shortcuts.firstOrNull { it.trigger.lowercase() == lower }?.expansion
    }

    /** Auto-correction candidate when pressing Space. */
    fun bestAutoCorrection(
        word: String,
        language: KeyboardLanguage,
        customWords: List<DictionaryWordEntity>
    ): String? {
        if (word.length < 3) return null
        val lower = word.lowercase()
        val pool = (customWords.filter { it.language == language.code }.map { it.word } +
            if (language == KeyboardLanguage.BANGLA) banglaWords else englishWords)
        if (pool.any { it.lowercase() == lower }) return null
        val candidate = pool
            .asSequence()
            .filter { abs(it.length - lower.length) <= 1 }
            .map { it to levenshtein(lower, it.lowercase()) }
            .filter { it.second == 1 }
            .minByOrNull { it.second }
            ?.first
        return candidate?.let { preserveCase(word, it) }
    }

    /** Convert Banglish word to Bangla Unicode using Avro Phonetic rules. */
    fun avroConvert(word: String): String = AvroPhoneticEngine.convertWord(word)

    /** Simple yet reliable swipe-typing word decoder based on visited key sequence & endpoints. */
    fun decodeSwipe(
        visitedKeys: List<Char>,
        language: KeyboardLanguage,
        customWords: List<DictionaryWordEntity>
    ): String? {
        if (visitedKeys.size < 2) return null
        val seq = visitedKeys.map { it.lowercaseChar() }
        val first = seq.first()
        val last = seq.last()
        val collapsed = buildString {
            for (c in seq) {
                if (isEmpty() || this.last() != c) append(c)
            }
        }
        val pool = if (language == KeyboardLanguage.BANGLA) {
            AvroPhoneticEngine.dictionaryKeys()
        } else {
            (customWords.filter { it.language == "en" }.map { it.word } + englishWords).distinct()
        }

        val candidates = pool.filter { word ->
            val w = word.lowercase()
            w.length >= 2 && w.first() == first && w.last() == last
        }

        val best = candidates.maxByOrNull { word ->
            val w = word.lowercase()
            val subseqRatio = subsequenceMatchScore(w, collapsed)
            val lengthDiff = abs(w.length - (collapsed.length * 0.72f))
            subseqRatio * 10f - lengthDiff
        } ?: return null

        return if (language == KeyboardLanguage.BANGLA) {
            AvroPhoneticEngine.dictionaryFirst(best) ?: AvroPhoneticEngine.convertWord(best)
        } else {
            best
        }
    }

    private fun subsequenceMatchScore(word: String, path: String): Float {
        var matched = 0
        var pIdx = 0
        for (ch in word) {
            val found = path.indexOf(ch, startIndex = pIdx)
            if (found >= 0) {
                matched++
                pIdx = found
            }
        }
        return matched.toFloat() / word.length.coerceAtLeast(1)
    }

    private fun preserveCase(typed: String, suggestion: String): String {
        if (typed.all { it.isUpperCase() } && typed.length > 1) return suggestion.uppercase()
        if (typed.firstOrNull()?.isUpperCase() == true) {
            return suggestion.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        return suggestion
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }

    /** Basic fallback rule-based Bangla phonetic mapper when word is not in curated map. */
    private fun transliterateBasicBangla(input: String): String {
        val tokens = listOf(
            "kh" to "খ", "gh" to "ঘ", "ch" to "চ", "jh" to "ঝ", "th" to "থ",
            "dh" to "ধ", "ph" to "ফ", "bh" to "ভ", "sh" to "শ", "ng" to "ং",
            "aa" to "া", "ee" to "ী", "oo" to "ু", "ou" to "ৌ", "oi" to "ৈ",
            "k" to "ক", "g" to "গ", "c" to "চ", "j" to "জ", "t" to "ত",
            "d" to "দ", "n" to "ন", "p" to "প", "f" to "ফ", "b" to "ব",
            "v" to "ভ", "m" to "ম", "y" to "য", "r" to "র", "l" to "ল",
            "s" to "স", "h" to "হ", "a" to "া", "i" to "ি", "u" to "ু",
            "e" to "ে", "o" to "ো"
        )
        val out = StringBuilder()
        var i = 0
        while (i < input.length) {
            var matched = false
            for ((k, v) in tokens) {
                if (input.startsWith(k, i)) {
                    if (out.isEmpty() && v in listOf("া", "ি", "ী", "ু", "ে", "ো", "ৈ", "ৌ")) {
                        out.append(
                            when (v) {
                                "া" -> "আ"; "ি" -> "ই"; "ী" -> "ঈ"; "ু" -> "উ"
                                "ে" -> "এ"; "ো" -> "ও"; "ৈ" -> "ঐ"; "ৌ" -> "ঔ"; else -> v
                            }
                        )
                    } else {
                        out.append(v)
                    }
                    i += k.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                out.append(input[i])
                i++
            }
        }
        return out.toString()
    }
}
