package com.example.ime

/**
 * Offline Avro Phonetic (অভ্র ফোনেটিক) engine for authentic Banglish → Bangla Unicode conversion.
 * Supports:
 * - High-frequency curated dictionary overrides for accurate everyday Bangla spelling
 * - Case-sensitive Avro phonetic mappings (T/D/N/S/R/O/I/U etc.)
 * - Independent vowels vs. vowel signs (কার)
 * - Automatic conjuncts / hasanta (যুক্তাক্ষর: pr→প্র, ndh→ন্ধ, st→স্ত, kSh→ক্ষ, etc.)
 * - Bangla numerals (0–9 → ০–৯) and special signs (ng→ং, ^→ঁ, :→ঃ, t`→ৎ)
 */
object AvroPhoneticEngine {

    private val exactDictionary = mapOf(
        "ami" to listOf("আমি", "আম"),
        "amar" to listOf("আমার"),
        "amra" to listOf("আমরা"),
        "amader" to listOf("আমাদের"),
        "amake" to listOf("আমাকে"),
        "tumi" to listOf("তুমি"),
        "tomar" to listOf("তোমার"),
        "tomra" to listOf("তোমরা"),
        "tomake" to listOf("তোমাকে"),
        "tui" to listOf("তুই"),
        "tor" to listOf("তোর"),
        "apni" to listOf("আপনি"),
        "apnar" to listOf("আপনার"),
        "apnara" to listOf("আপনারা"),
        "apnake" to listOf("আপনাকে"),
        "se" to listOf("সে"),
        "tar" to listOf("তার"),
        "tara" to listOf("তারা"),
        "tini" to listOf("তিনি"),
        "onar" to listOf("ওনার"),
        "eta" to listOf("এটা"),
        "ota" to listOf("ওটা"),
        "eita" to listOf("এইটা"),
        "oita" to listOf("ওইটা"),
        "ki" to listOf("কি", "কী"),
        "kee" to listOf("কী"),
        "keno" to listOf("কেন"),
        "kokhon" to listOf("কখন"),
        "kothay" to listOf("কোথায়"),
        "kothai" to listOf("কোথায়"),
        "kemon" to listOf("কেমন"),
        "kivabe" to listOf("কিভাবে", "কীভাবে"),
        "kibhabe" to listOf("কিভাবে", "কীভাবে"),
        "koto" to listOf("কত"),
        "kon" to listOf("কোন", "কোন্"),
        "konta" to listOf("কোনটা"),
        "ke" to listOf("কে"),
        "kara" to listOf("কারা"),
        "kake" to listOf("কাকে"),
        "acho" to listOf("আছো", "আছ"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "ache" to listOf("আছে"),
        "achis" to listOf("আছিস"),
        "chilo" to listOf("ছিল"),
        "chilen" to listOf("ছিলেন"),
        "chilam" to listOf("ছিলাম"),
        "bhalo" to listOf("ভালো", "ভাল"),
        "valo" to listOf("ভালো", "ভাল"),
        "bhalobasha" to listOf("ভালোবাসা"),
        "valobasha" to listOf("ভালোবাসা"),
        "bhalobashi" to listOf("ভালোবাসি"),
        "valobashi" to listOf("ভালোবাসি"),
        "khub" to listOf("খুব"),
        "onek" to listOf("অনেক"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "dhonyobad" to listOf("ধন্যবাদ"),
        "dhonnyobad" to listOf("ধন্যবাদ"),
        "shagotom" to listOf("স্বাগতম"),
        "swagotom" to listOf("স্বাগতম"),
        "bangla" to listOf("বাংলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "bangladeshi" to listOf("বাংলাদেশি", "বাংলাদেশী"),
        "dhaka" to listOf("ঢাকা"),
        "chattogram" to listOf("চট্টগ্রাম"),
        "chittagong" to listOf("চট্টগ্রাম"),
        "sylhet" to listOf("সিলেট"),
        "rajshahi" to listOf("রাজশাহী"),
        "khulna" to listOf("খুলনা"),
        "barishal" to listOf("বরিশাল"),
        "avro" to listOf("অভ্র"),
        "obhro" to listOf("অভ্র"),
        "ovro" to listOf("অভ্র"),
        "keyboard" to listOf("কিবোর্ড"),
        "bhasha" to listOf("ভাষা"),
        "vasa" to listOf("ভাষা"),
        "desh" to listOf("দেশ"),
        "sonar" to listOf("সোনার"),
        "shonar" to listOf("সোনার"),
        "sundor" to listOf("সুন্দর"),
        "shundor" to listOf("সুন্দর"),
        "darun" to listOf("দারুণ", "দারুন"),
        "chomotkar" to listOf("চমৎকার"),
        "bondhu" to listOf("বন্ধু"),
        "bondhura" to listOf("বন্ধুরা"),
        "poribar" to listOf("পরিবার"),
        "manush" to listOf("মানুষ"),
        "baba" to listOf("বাবা"),
        "ma" to listOf("মা"),
        "maa" to listOf("মা"),
        "bhai" to listOf("ভাই"),
        "vai" to listOf("ভাই"),
        "bon" to listOf("বোন"),
        "apu" to listOf("আপু"),
        "chele" to listOf("ছেলে"),
        "meye" to listOf("মেয়ে"),
        "bari" to listOf("বাড়ি"),
        "basa" to listOf("বাসা"),
        "basha" to listOf("বাসা"),
        "kaj" to listOf("কাজ"),
        "somoy" to listOf("সময়"),
        "shomoy" to listOf("সময়"),
        "aj" to listOf("আজ"),
        "ajke" to listOf("আজকে"),
        "kal" to listOf("কাল"),
        "kalke" to listOf("কালকে"),
        "agamin" to listOf("আগামী"),
        "agami" to listOf("আগামী"),
        "ekhon" to listOf("এখন"),
        "pore" to listOf("পরে"),
        "age" to listOf("আগে"),
        "din" to listOf("দিন"),
        "rat" to listOf("রাত"),
        "raat" to listOf("রাত"),
        "shokal" to listOf("সকাল"),
        "sokal" to listOf("সকাল"),
        "dupur" to listOf("দুপুর"),
        "bikal" to listOf("বিকাল"),
        "sondha" to listOf("সন্ধ্যা"),
        "shondha" to listOf("সন্ধ্যা"),
        "shuvo" to listOf("শুভ"),
        "subho" to listOf("শুভ"),
        "suvo" to listOf("শুভ"),
        "jonmodin" to listOf("জন্মদিন"),
        "ratree" to listOf("রাত্রি"),
        "ratri" to listOf("রাত্রি"),
        "haa" to listOf("হ্যাঁ"),
        "hya" to listOf("হ্যাঁ"),
        "ha" to listOf("হ্যাঁ", "হা"),
        "na" to listOf("না"),
        "nai" to listOf("নাই"),
        "nei" to listOf("নেই"),
        "accha" to listOf("আচ্ছা"),
        "achha" to listOf("আচ্ছা"),
        "assa" to listOf("আচ্ছা"),
        "thik" to listOf("ঠিক"),
        "bhul" to listOf("ভুল"),
        "vul" to listOf("ভুল"),
        "sotti" to listOf("সত্যি"),
        "shotti" to listOf("সত্যি"),
        "mittha" to listOf("মিথ্যা"),
        "kotha" to listOf("কথা"),
        "khobor" to listOf("খবর"),
        "proshno" to listOf("প্রশ্ন"),
        "uttor" to listOf("উত্তর"),
        "bissho" to listOf("বিশ্ব"),
        "bishwo" to listOf("বিশ্ব"),
        "shokol" to listOf("সকল"),
        "sobai" to listOf("সবাই"),
        "shobai" to listOf("সবাই"),
        "shob" to listOf("সব"),
        "sob" to listOf("সব"),
        "kichu" to listOf("কিছু"),
        "ektu" to listOf("একটু"),
        "ekta" to listOf("একটা"),
        "ekti" to listOf("একটি"),
        "duita" to listOf("দুইটা"),
        "tinta" to listOf("তিনটা"),
        "notun" to listOf("নতুন"),
        "puraton" to listOf("পুরাতন"),
        "purano" to listOf("পুরানো"),
        "boro" to listOf("বড়"),
        "choto" to listOf("ছোট"),
        "chhoto" to listOf("ছোট"),
        "druto" to listOf("দ্রুত"),
        "shohoj" to listOf("সহজ"),
        "sohoj" to listOf("সহজ"),
        "kothin" to listOf("কঠিন"),
        "nirapod" to listOf("নিরাপদ"),
        "kintu" to listOf("কিন্তু"),
        "ebong" to listOf("এবং"),
        "othoba" to listOf("অথবা"),
        "ba" to listOf("বা"),
        "jodi" to listOf("যদি"),
        "tobe" to listOf("তবে"),
        "tai" to listOf("তাই"),
        "karon" to listOf("কারণ"),
        "jonno" to listOf("জন্য"),
        "jonyo" to listOf("জন্য"),
        "sathe" to listOf("সাথে"),
        "shathe" to listOf("সাথে"),
        "theke" to listOf("থেকে"),
        "diye" to listOf("দিয়ে"),
        "niye" to listOf("নিয়ে"),
        "kore" to listOf("করে"),
        "koro" to listOf("করো", "কর"),
        "koren" to listOf("করেন"),
        "korchi" to listOf("করছি"),
        "korcho" to listOf("করছো"),
        "korchen" to listOf("করছেন"),
        "korbo" to listOf("করব"),
        "korte" to listOf("করতে"),
        "kora" to listOf("করা"),
        "kori" to listOf("করি"),
        "korechi" to listOf("করেছি"),
        "hobe" to listOf("হবে"),
        "hoy" to listOf("হয়"),
        "hoye" to listOf("হয়ে"),
        "hoyeche" to listOf("হয়েছে"),
        "hocche" to listOf("হচ্ছে"),
        "geche" to listOf("গেছে"),
        "jabo" to listOf("যাব"),
        "jao" to listOf("যাও"),
        "jan" to listOf("যান"),
        "jai" to listOf("যাই"),
        "jacchi" to listOf("যাচ্ছি"),
        "ashbo" to listOf("আসব"),
        "asbo" to listOf("আসব"),
        "esho" to listOf("এসো"),
        "asho" to listOf("আসো"),
        "ashchen" to listOf("আসছেন"),
        "khai" to listOf("খাই"),
        "khao" to listOf("খাও"),
        "kheyecho" to listOf("খেয়েছো"),
        "khabo" to listOf("খাব"),
        "khabar" to listOf("খাবার"),
        "pani" to listOf("পানি"),
        "jol" to listOf("জল"),
        "cha" to listOf("চা"),
        "bhat" to listOf("ভাত"),
        "vat" to listOf("ভাত"),
        "ghum" to listOf("ঘুম"),
        "ghumabo" to listOf("ঘুমাব"),
        "chai" to listOf("চাই", "চায়"),
        "dekho" to listOf("দেখো"),
        "dekhi" to listOf("দেখি"),
        "dekha" to listOf("দেখা"),
        "shuno" to listOf("শোনো"),
        "shuni" to listOf("শুনি"),
        "jano" to listOf("জানো"),
        "jani" to listOf("জানি"),
        "janina" to listOf("জানিনা"),
        "bujhi" to listOf("বুঝি"),
        "bujhechi" to listOf("বুঝেছি"),
        "mone" to listOf("মনে"),
        "pora" to listOf("পড়া"),
        "lekha" to listOf("লেখা"),
        "likhi" to listOf("লিখি"),
        "likhchi" to listOf("লিখছি"),
        "boi" to listOf("বই"),
        "gan" to listOf("গান"),
        "chobi" to listOf("ছবি"),
        "chhobi" to listOf("ছবি"),
        "kobita" to listOf("কবিতা"),
        "golpo" to listOf("গল্প"),
        "brishti" to listOf("বৃষ্টি"),
        "bristi" to listOf("বৃষ্টি"),
        "akash" to listOf("আকাশ"),
        "rod" to listOf("রোদ"),
        "batash" to listOf("বাতাস"),
        "ful" to listOf("ফুল"),
        "phul" to listOf("ফুল"),
        "nodi" to listOf("নদী"),
        "gach" to listOf("গাছ"),
        "dukkhito" to listOf("দুঃখিত"),
        "dukhito" to listOf("দুঃখিত"),
        "maf" to listOf("মাফ"),
        "khoma" to listOf("ক্ষমা"),
        "koma" to listOf("কমা"),
        "shukriya" to listOf("শুকরিয়া"),
        "salam" to listOf("সালাম", "আসসালামু আলাইকুম"),
        "assalamu" to listOf("আসসালামু"),
        "alaikum" to listOf("আলাইকুম"),
        "walaikum" to listOf("ওয়ালাইকুম"),
        "alhamdulillah" to listOf("আলহামদুলিল্লাহ"),
        "inshallah" to listOf("ইনশাআল্লাহ"),
        "mashallah" to listOf("মাশাআল্লাহ"),
        "subhanallah" to listOf("সুবহানাল্লাহ"),
        "dua" to listOf("দোয়া"),
        "doya" to listOf("দোয়া", "দয়া"),
        "nomoshkar" to listOf("নমস্কার"),
        "nomoskar" to listOf("নমস্কার"),
        "adab" to listOf("আদাব"),
        "message" to listOf("মেসেজ"),
        "phone" to listOf("ফোন"),
        "call" to listOf("কল"),
        "video" to listOf("ভিডিও"),
        "photo" to listOf("ফটো"),
        "add" to listOf("অ্যাড"),
        "taka" to listOf("টাকা"),
        "shoho" to listOf("সহ"),
        "ekhane" to listOf("এখানে"),
        "okhane" to listOf("ওখানে"),
        "shekhane" to listOf("সেখানে"),
        "jokhon" to listOf("যখন"),
        "tokhon" to listOf("তখন"),
        "ekhono" to listOf("এখনো"),
        "abar" to listOf("আবার"),
        "shudhu" to listOf("শুধু"),
        "sudhu" to listOf("শুধু"),
        "aro" to listOf("আরো", "আরও"),
        "ar" to listOf("আর"),
        "kache" to listOf("কাছে"),
        "dure" to listOf("দূরে"),
        "moddhe" to listOf("মধ্যে"),
        "upore" to listOf("উপরে"),
        "niche" to listOf("নিচে"),
        "piche" to listOf("পিছে"),
        "samne" to listOf("সামনে"),
        "bisesh" to listOf("বিশেষ"),
        "dorkar" to listOf("দরকার"),
        "proyojon" to listOf("প্রয়োজন"),
        "shombhob" to listOf("সম্ভব"),
        "oshombhob" to listOf("অসম্ভব"),
        "krishno" to listOf("কৃষ্ণ"),
        "swadhin" to listOf("স্বাধীন"),
        "swadhinota" to listOf("স্বাধীনতা"),
        "bishal" to listOf("বিশাল"),
        "priyo" to listOf("প্রিয়"),
        "mon" to listOf("মন"),
        "prithibi" to listOf("পৃথিবী"),
        "jibon" to listOf("জীবন"),
        "shopno" to listOf("স্বপ্ন"),
        "asha" to listOf("আশা"),
        "bhorosha" to listOf("ভরসা"),
        "sukh" to listOf("সুখ"),
        "dukkho" to listOf("দুঃখ"),
        "kanna" to listOf("কান্না"),
        "hashi" to listOf("হাসি"),
        "hasi" to listOf("হাসি")
    )

    private data class Rule(
        val pattern: String,
        val output: String,
        val kar: String? = null,
        val isVowel: Boolean = false,
        val isConsonant: Boolean = false,
        val skipKarWhenAfterConsonant: Boolean = false
    )

    // Ordered LONGEST-FIRST so digraphs/trigraphs match before single letters!
    private val rules: List<Rule> = listOf(
        // Trigraphs
        Rule("chh", "চ্ছ", isConsonant = true),
        Rule("cch", "চ্ছ", isConsonant = true),
        Rule("kSh", "ক্ষ", isConsonant = true),
        Rule("kkh", "ক্ষ", isConsonant = true),
        Rule("rri", "ঋ", kar = "ৃ", isVowel = true),
        Rule("NGg", "ঙ্গ", isConsonant = true),
        Rule("ndh", "ন্ধ", isConsonant = true),
        Rule("nth", "ন্থ", isConsonant = true),
        Rule("str", "স্ত্র", isConsonant = true),
        Rule("shn", "শ্ন", isConsonant = true),
        Rule("tth", "ত্থ", isConsonant = true),
        Rule("ddh", "দ্ধ", isConsonant = true),
        Rule("bhr", "ভ্র", isConsonant = true),
        Rule("shr", "শ্র", isConsonant = true),

        // Case-sensitive Digraphs
        Rule("Th", "ঠ", isConsonant = true),
        Rule("Dh", "ঢ", isConsonant = true),
        Rule("Sh", "ষ", isConsonant = true),
        Rule("Rh", "ঢ়", isConsonant = true),
        Rule("NG", "ঙ", isConsonant = true),
        Rule("OI", "ঐ", kar = "ৈ", isVowel = true),
        Rule("OU", "ঔ", kar = "ৌ", isVowel = true),
        Rule("t`", "ৎ", isConsonant = false),
        Rule("``", "্", isConsonant = false),

        // Standard Avro Digraphs
        Rule("kh", "খ", isConsonant = true),
        Rule("gh", "ঘ", isConsonant = true),
        Rule("ch", "চ", isConsonant = true),
        Rule("jh", "ঝ", isConsonant = true),
        Rule("th", "থ", isConsonant = true),
        Rule("dh", "ধ", isConsonant = true),
        Rule("ph", "ফ", isConsonant = true),
        Rule("bh", "ভ", isConsonant = true),
        Rule("sh", "শ", isConsonant = true),
        Rule("ng", "ং", isConsonant = false),
        Rule("ny", "ঞ", isConsonant = true),
        Rule("nd", "ন্দ", isConsonant = true),
        Rule("nt", "ন্ত", isConsonant = true),
        Rule("st", "স্ত", isConsonant = true),
        Rule("sk", "স্ক", isConsonant = true),
        Rule("sp", "স্প", isConsonant = true),
        Rule("sm", "স্ম", isConsonant = true),
        Rule("sw", "স্ব", isConsonant = true),
        Rule("pr", "প্র", isConsonant = true),
        Rule("tr", "ত্র", isConsonant = true),
        Rule("kr", "ক্র", isConsonant = true),
        Rule("gr", "গ্র", isConsonant = true),
        Rule("br", "ব্র", isConsonant = true),
        Rule("dr", "দ্র", isConsonant = true),
        Rule("mr", "ম্র", isConsonant = true),
        Rule("sr", "স্র", isConsonant = true),
        Rule("ee", "ঈ", kar = "ী", isVowel = true),
        Rule("oo", "ঊ", kar = "ূ", isVowel = true),
        Rule("oi", "ঐ", kar = "ৈ", isVowel = true),
        Rule("ou", "ঔ", kar = "ৌ", isVowel = true),
        Rule("aa", "আ", kar = "া", isVowel = true),
        Rule("ai", "আই", kar = "াই", isVowel = true),

        // Case-sensitive Single Letters
        Rule("T", "ট", isConsonant = true),
        Rule("D", "ড", isConsonant = true),
        Rule("N", "ণ", isConsonant = true),
        Rule("S", "ষ", isConsonant = true),
        Rule("R", "ড়", isConsonant = true),
        Rule("Y", "য়", isConsonant = true),
        Rule("G", "ঘ", isConsonant = true),
        Rule("J", "ঝ", isConsonant = true),
        Rule("K", "খ", isConsonant = true),
        Rule("B", "ভ", isConsonant = true),
        Rule("P", "ফ", isConsonant = true),
        Rule("C", "ছ", isConsonant = true),
        Rule("I", "ঈ", kar = "ী", isVowel = true),
        Rule("U", "ঊ", kar = "ূ", isVowel = true),
        Rule("O", "ও", kar = "ো", isVowel = true),
        Rule("Z", "্য", isConsonant = false),

        // Standard Single Letters (vowels)
        Rule("a", "আ", kar = "া", isVowel = true),
        Rule("i", "ই", kar = "ি", isVowel = true),
        Rule("u", "উ", kar = "ু", isVowel = true),
        Rule("e", "এ", kar = "ে", isVowel = true),
        Rule("o", "অ", kar = "ো", isVowel = true, skipKarWhenAfterConsonant = false),

        // Standard Single Letters (consonants)
        Rule("k", "ক", isConsonant = true),
        Rule("g", "গ", isConsonant = true),
        Rule("c", "চ", isConsonant = true),
        Rule("j", "জ", isConsonant = true),
        Rule("t", "ত", isConsonant = true),
        Rule("d", "দ", isConsonant = true),
        Rule("n", "ন", isConsonant = true),
        Rule("p", "প", isConsonant = true),
        Rule("f", "ফ", isConsonant = true),
        Rule("b", "ব", isConsonant = true),
        Rule("v", "ভ", isConsonant = true),
        Rule("m", "ম", isConsonant = true),
        Rule("z", "য", isConsonant = true),
        Rule("y", "য়", isConsonant = true),
        Rule("r", "র", isConsonant = true),
        Rule("l", "ল", isConsonant = true),
        Rule("s", "স", isConsonant = true),
        Rule("h", "হ", isConsonant = true),
        Rule("w", "ও", isVowel = true),
        Rule("q", "ক", isConsonant = true),
        Rule("x", "ক্স", isConsonant = true),

        // Special Avro diacritics & punctuation
        Rule("^", "ঁ", isConsonant = false),
        Rule(":", "ঃ", isConsonant = false),
        Rule("`", "্", isConsonant = false),

        // Bangla digits
        Rule("0", "০"), Rule("1", "১"), Rule("2", "২"), Rule("3", "৩"), Rule("4", "৪"),
        Rule("5", "৫"), Rule("6", "৬"), Rule("7", "৭"), Rule("8", "৮"), Rule("9", "৯")
    )

    /** Returns best Avro suggestions (primary Bangla output first + alternate + prefix matches). */
    fun suggestionsFor(input: String, maxResults: Int = 3): List<String> {
        val raw = input.trim()
        if (raw.isEmpty()) return emptyList()
        val lower = raw.lowercase()
        val results = LinkedHashSet<String>()

        // 1. Exact curated Avro dictionary match
        exactDictionary[lower]?.let { results.addAll(it) }

        // 2. Live rule-based Avro phonetic conversion (case-sensitive!)
        val converted = transliterate(raw)
        if (converted.isNotBlank()) results.add(converted)

        // 3. Prefix completions from dictionary
        if (results.size < maxResults) {
            exactDictionary.entries
                .asSequence()
                .filter { it.key.startsWith(lower) && it.key != lower }
                .take(3)
                .forEach { results.add(it.value.first()) }
        }

        // 4. Keep raw Banglish option if space remains
        if (results.size < maxResults && raw != converted) {
            results.add(raw)
        }
        return results.take(maxResults)
    }

    /** Primary Avro Bangla conversion used on Space / Enter auto-commit. */
    fun convertWord(input: String): String {
        val raw = input.trim()
        if (raw.isEmpty()) return raw
        val lower = raw.lowercase()
        exactDictionary[lower]?.firstOrNull()?.let { return it }
        return transliterate(raw)
    }

    /** Core rule-based Avro Phonetic parser. */
    fun transliterate(input: String): String {
        val out = StringBuilder()
        var i = 0
        var prevWasConsonant = false
        val len = input.length

        while (i < len) {
            var matched: Rule? = null
            for (rule in rules) {
                if (input.startsWith(rule.pattern, i)) {
                    matched = rule
                    break
                }
            }
            if (matched != null) {
                when {
                    matched.isVowel -> {
                        if (prevWasConsonant && matched.kar != null) {
                            // In Avro, lowercase 'o' after a consonant before another consonant or word-end
                            // is inherent (except words ending in 'o' where users often want ো like ভালো/করো).
                            if (matched.pattern == "o" && i + 1 < len) {
                                val nextChar = input[i + 1]
                                val nextIsConsonant = nextChar.isLetter() && nextChar.lowercaseChar() !in "aeiou"
                                if (nextIsConsonant) {
                                    // Inherent অ sound — omit explicit ো unless at start or explicit O
                                } else {
                                    out.append(matched.kar)
                                }
                            } else {
                                out.append(matched.kar)
                            }
                        } else {
                            out.append(matched.output)
                        }
                        prevWasConsonant = false
                    }
                    else -> {
                        out.append(matched.output)
                        prevWasConsonant = matched.isConsonant
                    }
                }
                i += matched.pattern.length
            } else {
                val ch = input[i]
                out.append(ch)
                prevWasConsonant = false
                i++
            }
        }
        return out.toString()
    }

    fun prefixLookup(prefix: String, maxResults: Int = 3): List<String> {
        val lower = prefix.trim().lowercase()
        if (lower.isEmpty()) return emptyList()
        return exactDictionary.entries
            .asSequence()
            .filter { it.key.startsWith(lower) }
            .map { it.value.first() }
            .distinct()
            .take(maxResults)
            .toList()
    }

    fun dictionaryKeys(): List<String> = exactDictionary.keys.toList()

    fun dictionaryFirst(key: String): String? = exactDictionary[key.lowercase()]?.firstOrNull()
}
