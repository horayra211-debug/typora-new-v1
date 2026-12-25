package com.example.ime

import com.example.data.model.BanglaInputMode
import com.example.data.model.KeyboardLanguage

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    MODE_SWITCH,
    LANG_SWITCH,
    SPACE,
    ENTER,
    COMMA,
    PERIOD,
    EMOJI
}

enum class KeyboardMode {
    ALPHA,
    NUMBERS,
    SYMBOLS
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val hint: String? = null,
    val alternates: List<String> = emptyList()
)

data class EmojiCategory(
    val label: String,
    val icon: String,
    val emojis: List<String>
)

object KeyboardLayouts {

    private val numberRow = listOf(
        KeySpec("1", "1", hint = "¹", alternates = listOf("1", "¹", "½", "⅓")),
        KeySpec("2", "2", hint = "²", alternates = listOf("2", "²", "⅔")),
        KeySpec("3", "3", hint = "³", alternates = listOf("3", "³", "¾")),
        KeySpec("4", "4", hint = "৳", alternates = listOf("4", "৳", "$")),
        KeySpec("5", "5", hint = "€", alternates = listOf("5", "€", "£")),
        KeySpec("6", "6"),
        KeySpec("7", "7"),
        KeySpec("8", "8"),
        KeySpec("9", "9"),
        KeySpec("0", "0", hint = "°", alternates = listOf("0", "°", "∅"))
    )

    private val banglaNumberRow = listOf(
        KeySpec("১", "১", hint = "1", alternates = listOf("১", "1")),
        KeySpec("২", "২", hint = "2", alternates = listOf("২", "2")),
        KeySpec("৩", "৩", hint = "3", alternates = listOf("৩", "3")),
        KeySpec("৪", "৪", hint = "4", alternates = listOf("৪", "4", "৳")),
        KeySpec("৫", "৫", hint = "5", alternates = listOf("৫", "5")),
        KeySpec("৬", "৬", hint = "6", alternates = listOf("৬", "6")),
        KeySpec("৭", "৭", hint = "7", alternates = listOf("৭", "7")),
        KeySpec("৮", "৮", hint = "8", alternates = listOf("৮", "8")),
        KeySpec("৯", "৯", hint = "9", alternates = listOf("৯", "9")),
        KeySpec("০", "০", hint = "0", alternates = listOf("০", "0"))
    )

    fun buildRows(
        language: KeyboardLanguage,
        banglaMode: BanglaInputMode,
        mode: KeyboardMode,
        isShifted: Boolean,
        isCapsLock: Boolean,
        includeNumberRow: Boolean,
        enterLabel: String
    ): List<List<KeySpec>> {
        val upper = isShifted || isCapsLock
        return when (mode) {
            KeyboardMode.NUMBERS -> numberRows(language, enterLabel)
            KeyboardMode.SYMBOLS -> symbolRows(language, enterLabel)
            KeyboardMode.ALPHA -> {
                if (language == KeyboardLanguage.BANGLA && banglaMode == BanglaInputMode.PROBHAT) {
                    banglaRows(upper, includeNumberRow, enterLabel)
                } else {
                    englishRows(language, upper, includeNumberRow, enterLabel)
                }
            }
        }
    }

    private fun englishRows(
        language: KeyboardLanguage,
        upper: Boolean,
        includeNumberRow: Boolean,
        enterLabel: String
    ): List<List<KeySpec>> {
        fun ch(c: String, hint: String? = null, alts: List<String> = emptyList()): KeySpec {
            val shown = if (upper) c.uppercase() else c
            val altMapped = if (upper) alts.map { it.uppercase() } else alts
            return KeySpec(label = shown, output = shown, hint = hint, alternates = altMapped)
        }

        val rows = mutableListOf<List<KeySpec>>()
        if (includeNumberRow) rows.add(numberRow)

        rows.add(
            listOf(
                ch("q", "1", listOf("1")),
                ch("w", "2", listOf("2", "ŵ")),
                ch("e", "3", listOf("3", "è", "é", "ê", "ë", "ē")),
                ch("r", "4", listOf("4", "ř")),
                ch("t", "5", listOf("5", "þ")),
                ch("y", "6", listOf("6", "ý", "ÿ")),
                ch("u", "7", listOf("7", "ù", "ú", "û", "ü", "ū")),
                ch("i", "8", listOf("8", "ì", "í", "î", "ï", "ī")),
                ch("o", "9", listOf("9", "ò", "ó", "ô", "õ", "ö", "ō", "ø")),
                ch("p", "0", listOf("0"))
            )
        )
        rows.add(
            listOf(
                ch("a", null, listOf("à", "á", "â", "ã", "ä", "å", "æ", "ā")),
                ch("s", null, listOf("ß", "ś", "š")),
                ch("d", null, listOf("ð", "ď")),
                ch("f"),
                ch("g", null, listOf("ğ")),
                ch("h"),
                ch("j"),
                ch("k"),
                ch("l", null, listOf("ł"))
            )
        )
        rows.add(
            listOf(
                KeySpec("SHIFT", type = KeyType.SHIFT, weight = 1.48f),
                ch("z", null, listOf("ž", "ź", "ż")),
                ch("x"),
                ch("c", null, listOf("ç", "ć", "č")),
                ch("v"),
                ch("b"),
                ch("n", null, listOf("ñ", "ń")),
                ch("m"),
                KeySpec("DEL", type = KeyType.BACKSPACE, weight = 1.48f)
            )
        )
        val spaceLabel = if (language == KeyboardLanguage.BANGLA) "অভ্র • বাংলা" else "English"
        rows.add(
            listOf(
                KeySpec("123", type = KeyType.MODE_SWITCH, weight = 1.32f),
                KeySpec(
                    if (language == KeyboardLanguage.BANGLA) "অভ্র" else "EN",
                    type = KeyType.LANG_SWITCH,
                    weight = 1.08f
                ),
                KeySpec(",", ",", type = KeyType.COMMA, weight = 0.85f, alternates = listOf(",", "'", "\"", ";", ":")),
                KeySpec(spaceLabel, " ", type = KeyType.SPACE, weight = 4.17f),
                KeySpec(".", ".", type = KeyType.PERIOD, weight = 0.85f, alternates = listOf(".", "!", "?", ",", ":", ";", "-")),
                KeySpec(enterLabel, "\n", type = KeyType.ENTER, weight = 1.55f)
            )
        )
        return rows
    }

    private fun banglaRows(
        shifted: Boolean,
        includeNumberRow: Boolean,
        enterLabel: String
    ): List<List<KeySpec>> {
        fun bk(u: String, s: String = u, hint: String? = null, alts: List<String> = emptyList()): KeySpec {
            val shown = if (shifted) s else u
            return KeySpec(shown, shown, hint = if (!shifted && s != u) s else hint, alternates = alts)
        }

        val rows = mutableListOf<List<KeySpec>>()
        if (includeNumberRow) rows.add(banglaNumberRow)

        rows.add(
            listOf(
                bk("দ", "ধ", alts = listOf("দ", "ধ", "ড", "ঢ")),
                bk("ূ", "ঊ", alts = listOf("ূ", "ঊ", "ু", "উ")),
                bk("ী", "ঈ", alts = listOf("ী", "ঈ", "ি", "ই")),
                bk("র", "ড়", alts = listOf("র", "ড়", "ঢ়", "ৃ")),
                bk("ট", "ঠ", alts = listOf("ট", "ঠ", "ত", "থ")),
                bk("এ", "ঐ", alts = listOf("এ", "ঐ", "ে", "ৈ")),
                bk("ু", "উ", alts = listOf("ু", "উ", "ূ", "ঊ")),
                bk("ি", "ই", alts = listOf("ি", "ই", "ী", "ঈ")),
                bk("ও", "ঔ", alts = listOf("ও", "ঔ", "ো", "ৌ")),
                bk("প", "ফ", alts = listOf("প", "ফ"))
            )
        )
        rows.add(
            listOf(
                bk("া", "আ", alts = listOf("া", "আ", "অ")),
                bk("স", "শ", alts = listOf("স", "শ", "ষ")),
                bk("ড", "ঢ", alts = listOf("ড", "ঢ", "দ", "ধ")),
                bk("ত", "থ", alts = listOf("ত", "থ", "ৎ")),
                bk("গ", "ঘ", alts = listOf("গ", "ঘ", "ঙ")),
                bk("হ", "ঃ", alts = listOf("হ", "ঃ", "ঁ")),
                bk("জ", "ঝ", alts = listOf("জ", "ঝ", "ঞ")),
                bk("ক", "খ", alts = listOf("ক", "খ")),
                bk("ল", "য়", alts = listOf("ল", "য়", "য")),
                bk("্", "অ", alts = listOf("্", "অ", "ৃ", "ং"))
            )
        )
        rows.add(
            listOf(
                KeySpec("SHIFT", type = KeyType.SHIFT, weight = 1.38f),
                bk("ে", "ৈ", alts = listOf("ে", "ৈ", "ো", "ৌ")),
                bk("য", "ঞ", alts = listOf("য", "ঞ", "য়")),
                bk("চ", "ছ", alts = listOf("চ", "ছ")),
                bk("ব", "ভ", alts = listOf("ব", "ভ")),
                bk("ন", "ণ", alts = listOf("ন", "ণ", "ঙ", "ং")),
                bk("ম", "ঁ", alts = listOf("ম", "ঁ", "ঃ")),
                KeySpec("DEL", type = KeyType.BACKSPACE, weight = 1.38f)
            )
        )
        rows.add(
            listOf(
                KeySpec("১২৩", type = KeyType.MODE_SWITCH, weight = 1.32f),
                KeySpec("বাং", type = KeyType.LANG_SWITCH, weight = 1.05f),
                KeySpec(",", ",", type = KeyType.COMMA, weight = 0.85f, alternates = listOf(",", "।", ";", ":")),
                KeySpec("বাংলা", " ", type = KeyType.SPACE, weight = 4.2f),
                KeySpec("।", "।", type = KeyType.PERIOD, weight = 0.85f, alternates = listOf("।", ".", "!", "?", "৳")),
                KeySpec(enterLabel, "\n", type = KeyType.ENTER, weight = 1.55f)
            )
        )
        return rows
    }

    private fun numberRows(language: KeyboardLanguage, enterLabel: String): List<List<KeySpec>> {
        val isBn = language == KeyboardLanguage.BANGLA
        val digits = if (isBn) {
            listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
        } else {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        }
        return listOf(
            digits.map { KeySpec(it, it) },
            listOf(
                KeySpec("-", "-"), KeySpec("/", "/"), KeySpec(":", ":"), KeySpec(";", ";"),
                KeySpec("(", "("), KeySpec(")", ")"), KeySpec(if (isBn) "৳" else "$", if (isBn) "৳" else "$"),
                KeySpec("&", "&"), KeySpec("@", "@"), KeySpec("\"", "\"")
            ),
            listOf(
                KeySpec("#+=", type = KeyType.MODE_SWITCH, weight = 1.48f),
                KeySpec(".", "."), KeySpec(",", ","), KeySpec("?", "?"),
                KeySpec("!", "!"), KeySpec("'", "'"), KeySpec("৳", "৳"),
                KeySpec("%", "%"),
                KeySpec("DEL", type = KeyType.BACKSPACE, weight = 1.48f)
            ),
            listOf(
                KeySpec(if (isBn) "কখ" else "ABC", type = KeyType.MODE_SWITCH, weight = 1.32f),
                KeySpec(if (isBn) "বাং" else "EN", type = KeyType.LANG_SWITCH, weight = 1.05f),
                KeySpec("😊", type = KeyType.EMOJI, weight = 0.9f),
                KeySpec(if (isBn) "বাংলা" else "English", " ", type = KeyType.SPACE, weight = 4.15f),
                KeySpec(if (isBn) "।" else ".", if (isBn) "।" else ".", type = KeyType.PERIOD, weight = 0.85f),
                KeySpec(enterLabel, "\n", type = KeyType.ENTER, weight = 1.55f)
            )
        )
    }

    private fun symbolRows(language: KeyboardLanguage, enterLabel: String): List<List<KeySpec>> {
        val isBn = language == KeyboardLanguage.BANGLA
        return listOf(
            listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map { KeySpec(it, it) },
            listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map { KeySpec(it, it) },
            listOf(
                KeySpec(if (isBn) "১২৩" else "123", type = KeyType.MODE_SWITCH, weight = 1.48f),
                KeySpec("।", "।"), KeySpec("°", "°"), KeySpec("×", "×"),
                KeySpec("÷", "÷"), KeySpec("✓", "✓"), KeySpec("→", "→"),
                KeySpec("…", "…"),
                KeySpec("DEL", type = KeyType.BACKSPACE, weight = 1.48f)
            ),
            listOf(
                KeySpec(if (isBn) "কখ" else "ABC", type = KeyType.MODE_SWITCH, weight = 1.32f),
                KeySpec(if (isBn) "বাং" else "EN", type = KeyType.LANG_SWITCH, weight = 1.05f),
                KeySpec("😊", type = KeyType.EMOJI, weight = 0.9f),
                KeySpec(if (isBn) "বাংলা" else "English", " ", type = KeyType.SPACE, weight = 4.15f),
                KeySpec("©", "©", type = KeyType.PERIOD, weight = 0.85f),
                KeySpec(enterLabel, "\n", type = KeyType.ENTER, weight = 1.55f)
            )
        )
    }

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            "Smileys", "😀",
            listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃", "🫠", "😉", "😊", "😇", "🥰", "😍",
                "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢",
                "🫣", "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑", "😶", "🫥", "😶‍🌫️", "😏", "😒", "🙄", "😬", "😮‍💨",
                "🤥", "🫨", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴",
                "😵", "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐", "😕", "🫤", "😟", "🙁", "☹️", "😮", "😯",
                "😲", "😳", "🥺", "🥹", "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣", "😞", "😓",
                "😩", "😫", "🥱", "😤", "😡", "😠", "🤬", "😈", "👿", "💀", "☠️", "💩", "🤡", "👹", "👺", "👻",
                "👽", "👾", "🤖", "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾", "🙈", "🙉", "🙊", "💋",
                "💯", "💢", "💥", "💫", "💦", "💨", "🕳️", "💬", "👁️‍🗨️", "🗨️", "🗯️", "💭", "💤", "🔥", "✨", "⭐",
                "🙂‍↔️", "🙂‍↕️", "🥸", "🫶", "🥹", "🫠", "🫣", "🫢", "🫡", "🫨", "🫥", "🫤", "🫦", "🫧", "🫩", "💗"
            ).distinct()
        ),
        EmojiCategory(
            "People", "👋",
            listOf(
                "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "🫷", "🫸", "👌", "🤌", "🤏", "✌️", "🤞",
                "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛",
                "🤜", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳", "💪", "🦾", "🦿", "🦵", "🦶",
                "👂", "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴", "👀", "👁️", "👅", "👄", "🫦", "👶", "🧒", "👦",
                "👧", "🧑", "👱", "👨", "🧔", "👩", "🧓", "👴", "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋", "🧏",
                "🙇", "🤦", "🤷", "👮", "🕵️", "💂", "🥷", "👷", "🫅", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰",
                "🤰", "🫃", "🫄", "🤱", "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜", "🧝", "🧞", "🧟",
                "💆", "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺", "👯", "🧖", "🧗", "🤸", "🏋️", "🤼", "🚴", "🧘",
                "🧑‍⚕️", "🧑‍🎓", "🧑‍🏫", "🧑‍⚖️", "🧑‍🌾", "🧑‍🍳", "🧑‍🔧", "🧑‍🏭", "🧑‍💼", "🧑‍🔬", "🧑‍💻", "🧑‍🎤", "🧑‍🎨", "🧑‍✈️", "🧑‍🚀", "🧑‍🚒",
                "👨‍⚕️", "👩‍⚕️", "👨‍🎓", "👩‍🎓", "👨‍🏫", "👩‍🏫", "👨‍🍳", "👩‍🍳", "👨‍💻", "👩‍💻", "👨‍🚀", "👩‍🚀", "👨‍✈️", "👩‍✈️", "👨‍🚒", "👩‍🚒",
                "👨‍🔧", "👩‍🔧", "👨‍🎨", "👩‍🎨", "👨‍🎤", "👩‍🎤", "👨‍🌾", "👩‍🌾", "👨‍💼", "👩‍💼", "👨‍🔬", "👩‍🔬", "👨‍⚖️", "👩‍⚖️", "👨‍🏭", "👩‍🏭",
                "🧑‍🍼", "👨‍🍼", "👩‍🍼", "🧑‍🎄", "🧑‍🦯", "🧑‍🦼", "🧑‍🦽", "👨‍👩‍👦", "👨‍👩‍👧", "👨‍👩‍👧‍👦", "👨‍👩‍👦‍👦", "👨‍👩‍👧‍👧", "🗣️", "👤", "👥", "🫂",
                "👣", "🫆", "🤵‍♂️", "🤵‍♀️", "👰‍♂️", "👰‍♀️", "🧔‍♂️", "🧔‍♀️", "👱‍♂️", "👱‍♀️", "🙋‍♂️", "🙋‍♀️", "🤦‍♂️", "🤦‍♀️", "🤷‍♂️", "🤷‍♀️"
            ).distinct()
        ),
        EmojiCategory(
            "Hearts", "❤️",
            listOf(
                "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🤎", "🖤", "🩶", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
                "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟", "♥️", "💌", "💐", "🌹", "🥀", "🌺", "🌸", "💮",
                "🪷", "🌷", "🌼", "🌻", "✨", "🌟", "💫", "⭐", "🌠", "🌌", "🎀", "🎁", "💎", "💍", "👑", "🫧",
                "🫂", "👩‍❤️‍👨", "👨‍❤️‍👨", "👩‍❤️‍👩", "💑", "💏", "🥂", "🍾", "🎉", "🎊", "🎈", "🎂", "🍰", "🧁", "🍫", "🍬",
                "🍭", "🌈", "☀️", "🌤️", "⛅", "🌙", "🌛", "🌜", "🌝", "🌚", "🪐", "🎆", "🎇", "🧨", "🪅", "🪄",
                "🎵", "🎶", "🎼", "🕊️", "🦋", "🦢", "🦚", "🦩", "🔮", "🧿", "🍀", "🌿", "☘️", "🍁", "❄️", "💋",
                "😘", "🥰", "😍", "🫶", "🤝", "🙏", "🕯️", "🧸", "🪞", "🪩", "🎊", "🎐", "🎏", "🎎", "🧧", "🏮",
                "🫀", "💓", "👩‍❤️‍💋‍👨", "👨‍❤️‍💋‍👨", "👩‍❤️‍💋‍👩", "💋", "🫶", "🤗", "🥺", "🥹", "🪻", "🪺", "🪹", "🌙", "✨", "💎"
            ).distinct()
        ),
        EmojiCategory(
            "Nature", "🌿",
            listOf(
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐽", "🐸",
                "🐵", "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦", "🐤", "🐣", "🐥", "🦆", "🦅", "🦉", "🦇", "🐺",
                "🐗", "🐴", "🦄", "🐝", "🪱", "🐛", "🦋", "🐌", "🐞", "🐜", "🪰", "🪲", "🪳", "🦟", "🦗", "🕷️",
                "🕸️", "🦂", "🐢", "🐍", "🦎", "🦖", "🦕", "🐙", "🦑", "🦐", "🦞", "🦀", "🐡", "🐠", "🐟", "🐬",
                "🐳", "🐋", "🦈", "🦭", "🐊", "🐅", "🐆", "🦓", "🦍", "🦧", "🦣", "🐘", "🦛", "🦏", "🐪", "🐫",
                "🦒", "🦘", "🦬", "🐃", "🐂", "🐄", "🐎", "🐖", "🐏", "🐑", "🦙", "🐐", "🦌", "🐕", "🐩", "🦮",
                "🐕‍🦺", "🐈", "🐈‍⬛", "🐓", "🦃", "🦤", "🦚", "🦜", "🦢", "🦩", "🕊️", "🐇", "🦝", "🦨", "🦡", "🦫",
                "🦦", "🦥", "🐿️", "🦔", "🐾", "🐉", "🐲", "🫎", "🫏", "🪽", "🐦‍⬛", "🪿", "🪼", "🪸", "🐦‍🔥", "🌵",
                "🎄", "🌲", "🌳", "🌴", "🪵", "🌱", "🌿", "☘️", "🍀", "🎍", "🪴", "🎋", "🍃", "🍂", "🍁", "🍄",
                "🍄‍🟫", "🐚", "🪨", "🌾", "💐", "🌷", "🌹", "🥀", "🌺", "🌸", "🌼", "🌻", "🪻", "🪷", "🪹", "🪺",
                "🌞", "🌝", "🌛", "🌜", "🌚", "🌕", "🌖", "🌗", "🌘", "🌑", "🌒", "🌓", "🌔", "🌙", "🌎", "🌍",
                "🌏", "🪐", "💫", "⭐", "🌟", "✨", "⚡", "☄️", "💥", "🔥", "🌪️", "🌈", "☀️", "🌤️", "⛅", "🌥️",
                "☁️", "🌦️", "🌧️", "⛈️", "🌩️", "🌨️", "❄️", "☃️", "⛄", "🌬️", "💨", "💧", "💦", "☔", "🌊", "🌫️",
                "☂️", "☔", "🌋", "🏔️", "⛰️", "🗻", "🏝️", "🏜️", "🏖️", "🌅", "🌄", "🌠", "🌌", "🌃", "🌆", "🌇"
            ).distinct()
        ),
        EmojiCategory(
            "Food", "🍕",
            listOf(
                "🍇", "🍈", "🍉", "🍊", "🍋", "🍋‍🟩", "🍌", "🍍", "🥭", "🍎", "🍏", "🍐", "🍑", "🍒", "🍓", "🫐",
                "🥝", "🍅", "🫒", "🥥", "🥑", "🍆", "🥔", "🥕", "🌽", "🌶️", "🫑", "🥒", "🥬", "🥦", "🧄", "🧅",
                "🥜", "🫘", "🌰", "🫚", "🫛", "🍞", "🥐", "🥖", "🫓", "🥨", "🥯", "🥞", "🧇", "🧀", "🍖", "🍗",
                "🥩", "🥓", "🍔", "🍟", "🍕", "🌭", "🥪", "🌮", "🌯", "🫔", "🥙", "🧆", "🥚", "🍳", "🥘", "🍲",
                "🫕", "🥣", "🥗", "🍿", "🧈", "🧂", "🥫", "🍱", "🍘", "🍙", "🍚", "🍛", "🍜", "🍝", "🍠", "🍢",
                "🍣", "🍤", "🍥", "🥮", "🍡", "🥟", "🥠", "🥡", "🦀", "🦞", "🦐", "🦑", "🦪", "🍦", "🍧", "🍨",
                "🍩", "🍪", "🎂", "🍰", "🧁", "🥧", "🍫", "🍬", "🍭", "🍮", "🍯", "🍼", "🥛", "☕", "🫖", "🍵",
                "🍶", "🍾", "🍷", "🍸", "🍹", "🍺", "🍻", "🥂", "🥃", "🫗", "🥤", "🧋", "🧃", "🧉", "🧊", "🥢",
                "🍽️", "🍴", "🥄", "🔪", "🫙", "🏺", "🫜", "🪹", "🌰", "🍄", "🌾", "🍖", "🍗", "🥟", "🍤", "🍛"
            ).distinct()
        ),
        EmojiCategory(
            "Travel", "✈️",
            listOf(
                "🌍", "🌎", "🌏", "🌐", "🗺️", "🗾", "🧭", "🏔️", "⛰️", "🌋", "🗻", "🏕️", "🏖️", "🏜️", "🏝️", "🏞️",
                "🏟️", "🏛️", "🏗️", "🧱", "🪨", "🪵", "🛖", "🏘️", "🏚️", "🏠", "🏡", "🏢", "🏣", "🏤", "🏥", "🏦",
                "🏨", "🏩", "🏪", "🏫", "🏬", "🏭", "🏯", "🏰", "💒", "🗼", "🗽", "⛪", "🕌", "🛕", "🕍", "⛩️",
                "🕋", "⛲", "⛺", "🌁", "🌃", "🏙️", "🌄", "🌅", "🌆", "🌇", "🌉", "♨️", "🎠", "🛝", "🎡", "🎢",
                "💈", "🎪", "🚂", "🚃", "🚄", "🚅", "🚆", "🚇", "🚈", "🚉", "🚊", "🚝", "🚞", "🚋", "🚌", "🚍",
                "🚎", "🚐", "🚑", "🚒", "🚓", "🚔", "🚕", "🚖", "🚗", "🚘", "🚙", "🛻", "🚚", "🚛", "🚜", "🏎️",
                "🏍️", "🛵", "🦽", "🦼", "🛺", "🚲", "🛴", "🛹", "🛼", "🚏", "🛣️", "🛤️", "🛢️", "⛽", "🛞", "🚨",
                "🚥", "🚦", "🛑", "🚧", "⚓", "🛟", "⛵", "🛶", "🚤", "🛳️", "⛴️", "🛥️", "🚢", "✈️", "🛩️", "🛫",
                "🛬", "🪂", "💺", "🚁", "🚟", "🚠", "🚡", "🛰️", "🚀", "🛸", "🛎️", "🧳", "⌛", "⏳", "⌚", "⏰",
                "⏱️", "⏲️", "🕰️", "🕛", "🕧", "🕐", "🕜", "🕑", "🕝", "🕒", "🕞", "🕓", "🕟", "🕔", "🕠", "🕕",
                "🕡", "🕖", "🕢", "🕗", "🕣", "🕘", "🕤", "🕙", "🕥", "🕚", "🕦", "🌑", "🌒", "🌓", "🌔", "🌕",
                "🌖", "🌗", "🌘", "🌙", "🌚", "🌛", "🌜", "🌡️", "☀️", "🌝", "🌞", "🪐", "⭐", "🌟", "🌠", "🌌"
            ).distinct()
        ),
        EmojiCategory(
            "Sports", "⚽",
            listOf(
                "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱", "🪀", "🏓", "🏸", "🏒", "🏑", "🥍",
                "🏏", "🪃", "🥅", "⛳", "🪁", "🏹", "🎣", "🤿", "🥊", "🥋", "🎽", "🛹", "🛼", "🛷", "⛸️", "🥌",
                "🎿", "⛷️", "🏂", "🪂", "🏋️", "🤼", "🤸", "⛹️", "🤺", "🤾", "🏌️", "🏇", "🧘", "🏄", "🏊", "🤽",
                "🚣", "🧗", "🚵", "🚴", "🏆", "🥇", "🥈", "🥉", "🏅", "🎖️", "🏵️", "🎗️", "🎫", "🎟️", "🎪", "🤹",
                "🎭", "🩰", "🎨", "🎬", "🎤", "🎧", "🎼", "🎹", "🥁", "🪘", "🎷", "🎺", "🪗", "🎸", "🪕", "🎻",
                "🎲", "♟️", "🎯", "🎳", "🎮", "🕹️", "🎰", "🧩", "🎉", "🎊", "🎈", "🎀", "🎁", "🎆", "🎇", "🧨",
                "✨", "🎃", "🎄", "🎋", "🎍", "🎎", "🎏", "🎐", "🎑", "🧧", "🪅", "🪩", "🪄", "🎴", "🀄", "🃏",
                "♠️", "♥️", "♦️", "♣️", "🧵", "🪡", "🧶", "🪢", "👓", "🕶️", "🤿", "🎿", "🏇", "🏋️‍♂️", "🏋️‍♀️", "🚴‍♂️",
                "🚴‍♀️", "🏊‍♂️", "🏊‍♀️", "🏃‍♂️", "🏃‍♀️", "🧘‍♂️", "🧘‍♀️", "🏄‍♂️", "🏄‍♀️", "🧗‍♂️", "🧗‍♀️", "🤸‍♂️", "🤸‍♀️", "🤾‍♂️", "🤾‍♀️", "🏌️‍♂️"
            ).distinct()
        ),
        EmojiCategory(
            "Objects", "📱",
            listOf(
                "📱", "📲", "☎️", "📞", "📟", "📠", "🔋", "🪫", "🔌", "💻", "🖥️", "🖨️", "⌨️", "🖱️", "🖲️", "💽",
                "💾", "💿", "📀", "🧮", "🎥", "🎞️", "📽️", "🎬", "📺", "📷", "📸", "📹", "📼", "🔍", "🔎", "🕯️",
                "💡", "🔦", "🏮", "🪔", "📔", "📕", "📖", "📗", "📘", "📙", "📚", "📓", "📒", "📃", "📜", "📄",
                "📰", "🗞️", "📑", "🔖", "🏷️", "💰", "🪙", "💴", "💵", "💶", "💷", "💸", "💳", "🧾", "💹", "✉️",
                "📧", "📨", "📩", "📤", "📥", "📦", "📫", "📪", "📬", "📭", "📮", "🗳️", "✏️", "✒️", "🖋️", "🖊️",
                "🖌️", "🖍️", "📝", "💼", "📁", "📂", "🗂️", "📅", "📆", "🗒️", "🗓️", "📇", "📈", "📉", "📊", "📋",
                "📌", "📍", "📎", "🖇️", "📏", "📐", "✂️", "🗃️", "🗄️", "🗑️", "🔒", "🔓", "🔏", "🔐", "🔑", "🗝️",
                "🔨", "🪓", "⛏️", "⚒️", "🛠️", "🗡️", "⚔️", "💣", "🪃", "🛡️", "🪚", "🔧", "🪛", "🔩", "⚙️", "🗜️",
                "⚖️", "🦯", "🔗", "⛓️", "⛓️‍💥", "🪝", "🧰", "🧲", "🪜", "⚗️", "🧪", "🧫", "🧬", "🔬", "🔭", "📡",
                "💉", "🩸", "💊", "🩹", "🩼", "🩺", "🩻", "🚪", "🛗", "🪞", "🪟", "🛏️", "🛋️", "🪑", "🚽", "🪠",
                "🚿", "🛁", "🪤", "🪒", "🧴", "🧷", "🧹", "🧺", "🧻", "🪣", "🧼", "🫧", "🪥", "🧽", "🧯", "🛒",
                "👓", "🕶️", "🥽", "🧥", "👔", "👕", "👖", "🧣", "🧤", "🧦", "👗", "👘", "🥻", "🩱", "🩲", "🩳",
                "👙", "👚", "👛", "👜", "👝", "🎒", "🩴", "👞", "👟", "🥾", "🥿", "👠", "👡", "🩰", "👢", "👑",
                "👒", "🎩", "🎓", "🧢", "🪖", "⛑️", "📿", "💄", "💍", "💎", "🔇", "🔈", "🔉", "🔊", "📢", "📣",
                "📯", "🔔", "🔕", "📻", "🎙️", "🎚️", "🎛️", "🪇", "🪈", "🪭", "🪮", "🪯", "🪪", "🛍️", "🪑", "🎁",
                "🧸", "🏺", "🗿", "🪧", "🪤", "🪡", "🧵", "🧶", "🪢", "🪙", "🧿", "🔮", "📿", "🚬", "⚰️", "🪦",
                "⚱️", "💌", "🛋️", "🪒", "🪞", "🪟", "🪠", "🪆", "🏮", "🪅", "🪭", "🪮", "🪈", "🪇", "🪺", "🪹"
            ).distinct()
        ),
        EmojiCategory(
            "Symbols", "🇧🇩",
            listOf(
                // Flags (South Asia, Middle East, Global)
                "🇧🇩", "🇮🇳", "🇵🇰", "🇳🇵", "🇱🇰", "🇧🇹", "🇲🇻", "🇦🇫", "🇸🇦", "🇦🇪", "🇶🇦", "🇰🇼", "🇴🇲", "🇧🇭", "🇮🇶", "🇮🇷",
                "🇹🇷", "🇪🇬", "🇯🇴", "🇱🇧", "🇸🇾", "🇾🇪", "🇲🇦", "🇩🇿", "🇹🇳", "🇱🇾", "🇸🇩", "🇵🇸", "🇲🇾", "🇸🇬", "🇮🇩", "🇹🇭",
                "🇻🇳", "🇵🇭", "🇲🇲", "🇰🇭", "🇱🇦", "🇧🇳", "🇯🇵", "🇰🇷", "🇨🇳", "🇹🇼", "🇭🇰", "🇲🇴", "🇲🇳", "🇰🇿", "🇺🇿", "🇹🇲",
                "🇺🇸", "🇬🇧", "🇨🇦", "🇦🇺", "🇳🇿", "🇮🇪", "🇩🇪", "🇫🇷", "🇮🇹", "🇪🇸", "🇵🇹", "🇳🇱", "🇧🇪", "🇨🇭", "🇦🇹", "🇸🇪",
                "🇳🇴", "🇩🇰", "🇫🇮", "🇮🇸", "🇵🇱", "🇨🇿", "🇸🇰", "🇭🇺", "🇷🇴", "🇧🇬", "🇬🇷", "🇭🇷", "🇷🇸", "🇸🇮", "🇺🇦", "🇷🇺",
                "🇧🇷", "🇦🇷", "🇨🇱", "🇨🇴", "🇵🇪", "🇻🇪", "🇪🇨", "🇺🇾", "🇵🇾", "🇧🇴", "🇲🇽", "🇨🇺", "🇯🇲", "🇿🇦", "🇳🇬", "🇰🇪",
                "🇪🇹", "🇬🇭", "🇹🇿", "🇺🇬", "🇸🇳", "🇨🇲", "🇨🇮", "🇲🇦", "🇿🇼", "🏴󠁧󠁢󠁥󠁮󠁧󠁿", "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "🏴󠁧󠁢󠁷󠁬󠁳󠁿", "🇪🇺", "🇺🇳", "🏳️", "🏴",
                "🏁", "🚩", "🏳️‍🌈", "🏳️‍⚧️", "🏴‍☠️", "🎌",
                // Core Symbols & Badges
                "❤️", "💔", "💯", "💢", "💥", "💫", "💦", "💨", "⚡", "🔥", "✅", "☑️", "✔️", "❌", "❎", "➕",
                "➖", "➗", "✖️", "🟰", "♾️", "💲", "💱", "™️", "©️", "®️", "〰️", "➰", "➿", "🔚", "🔙", "🔛",
                "🔝", "🔜", "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "🟤", "⚫", "⚪", "🟥", "🟧", "🟨", "🟩", "🟦",
                "🟪", "🟫", "⬛", "⬜", "◼️", "◻️", "◾", "◽", "▪️", "▫️", "🔶", "🔷", "🔸", "🔹", "🔺", "🔻",
                "💠", "🔘", "🔳", "🔲", "⬆️", "↗️", "➡️", "↘️", "⬇️", "↙️", "⬅️", "↖️", "↕️", "↔️", "↩️", "↪️",
                "⤴️", "⤵️", "🔃", "🔄", "🔁", "🔂", "▶️", "⏩", "⏭️", "⏯️", "◀️", "⏪", "⏮️", "🔼", "⏫", "🔽",
                "⏬", "⏸️", "⏹️", "⏺️", "⏏️", "🎦", "🔅", "🔆", "📶", "📳", "📴", "⚠️", "🚸", "⛔", "🚫", "🚳",
                "🚭", "🚯", "🚱", "🚷", "📵", "🔞", "☢️", "☣️", "‼️", "⁉️", "❓", "❔", "❕", "❗", "♈", "♉",
                "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓", "⛎", "🔀", "0️⃣", "1️⃣", "2️⃣", "3️⃣",
                "4️⃣", "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "🔟", "#️⃣", "*️⃣", "ℹ️", "🔤", "🔡", "🔠", "🆖", "🆗", "🆙",
                "🆒", "🆕", "🆓", "🆔", "🆕", "🅰️", "🆎", "🅱️", "🆑", "🅾️", "🆘", "🅿️", "♿", "🚭", "♻️", "⚜️",
                "🔱", "📛", "🔰", "⭕", "🌐", "💠", "Ⓜ️", "🌀", "💤", "🏧", "🚾", "🛂", "🛃", "🛄", "🛅", "🚹",
                "🚺", "🚼", "⚧️", "🚻", "🚮", "✡️", "☸️", "☯️", "✝️", "☦️", "☪️", "☮️", "🕎", "🔯", "🕉️", "🪯"
            ).distinct()
        )
    )
}
