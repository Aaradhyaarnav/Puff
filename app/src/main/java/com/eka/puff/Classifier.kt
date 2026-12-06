package com.eka.puff

/**
 * Tiny offline "is this reel useful?" guesser.
 * It looks at the caption, hashtags, audio name etc. and counts clue words.
 * Add your own words to the lists below to make Puff smarter.
 */
object Classifier {

    private val good = setOf(
        "study", "studies", "studying", "exam", "exams", "physics", "chemistry", "biology", "maths", "math",
        "jee", "neet", "upsc", "ssc", "cbse", "icse", "ncert", "lecture", "learn", "learning", "tutorial",
        "explained", "explain", "explainer", "science", "history", "geography", "facts", "fact", "knowledge",
        "gk", "coding", "code", "python", "java", "javascript", "programming", "developer", "engineering",
        "robotics", "arduino", "esp32", "electronics", "finance", "investing", "investment", "productivity",
        "motivation", "motivational", "discipline", "success", "mindset", "focus", "tips", "skill", "skills",
        "career", "english", "grammar", "vocabulary", "interview", "book", "books", "reading", "education",
        "educational", "teacher", "padhai", "gyan", "gyaan", "sikho", "seekho", "space", "nasa", "isro",
        "startup", "business", "economy", "documentary", "experiment", "physicswallah", "unacademy",
        "revision", "notes", "formula", "theorem", "concept", "concepts", "upsc2026", "boards", "olympiad"
    )
    private val goodRoots = listOf("motivat", "educat", "scienc", "physic", "chemist", "biolog", "mathemat", "learn", "studytip", "upsc", "neet", "jee20")
    private val goodPhrases = listOf(
        "how to", "did you know", "board exam", "machine learning", "self improvement", "study tips",
        "fun fact", "step by step", "life lesson", "must know", "important question"
    )
    private val goodEmoji = listOf("📚", "🧠", "💡", "📖", "✍️", "🧪", "🔬", "📈")

    private val bad = setOf(
        "meme", "memes", "funny", "comedy", "lol", "lmao", "prank", "roast", "cringe", "relatable", "trend",
        "trending", "viral", "fyp", "foryou", "foryoupage", "dance", "dancing", "edit", "edits", "song",
        "vibe", "vibes", "aesthetic", "couple", "crush", "gf", "bf", "breakup", "shayari", "troll", "trolling",
        "fun", "masti", "bakchodi", "reaction", "challenge", "bgmi", "freefire", "ff", "pubg", "minecraft",
        "bollywood", "attitude", "savage", "sigma", "rizz", "skibidi", "brainrot", "jokes", "joke", "haha",
        "hahaha", "comedyvideos", "funnyvideos", "memesdaily", "desimemes", "timepass", "status", "lipsync"
    )
    private val badRoots = listOf("memes", "funny", "comedy", "prank", "dankmeme", "trendin", "reelsinsta")
    private val badPhrases = listOf("wait for it", "try not to laugh", "watch till end", "tag your")
    private val badEmoji = listOf("😂", "🤣", "💀", "😭", "🤡", "😹")

    private val splitter = Regex("[^\\p{L}\\p{N}]+")

    fun classify(texts: Collection<String>): Kind {
        val raw = texts.joinToString(" ").lowercase()
        val words = raw.split(splitter).filter { it.isNotEmpty() }
        val joined = " " + words.joinToString(" ") + " "

        var g = goodPhrases.count { joined.contains(" $it ") } + goodEmoji.count { raw.contains(it) }
        var b = badPhrases.count { joined.contains(" $it ") } + badEmoji.count { raw.contains(it) }
        for (w in words.toHashSet()) {
            if (w in good || goodRoots.any { w.startsWith(it) }) g++
            if (w in bad || badRoots.any { w.startsWith(it) }) b++
        }
        return when {
            g > b -> Kind.GOOD
            b > g -> Kind.TIMEPASS
            else -> Kind.NEUTRAL
        }
    }
}
