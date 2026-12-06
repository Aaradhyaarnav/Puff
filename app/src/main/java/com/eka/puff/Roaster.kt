package com.eka.puff

import android.content.Context
import kotlin.random.Random

data class Line(val text: String, val shock: Boolean = false)

/** All of Puff's jokes. {n} = reel number, {min} = minutes spent on reels today. */
object Roaster {
    private var last = ""

    private val badCommon = listOf(
        "Reel #{n}. Your brain just switched to airplane mode ✈️",
        "Another meme? Your thumb is getting more exercise than you 💪",
        "{min} min on reels today. A movie would have had a better story 🎬",
        "Puff is judging. Silently. Okay, not silently 👀",
        "That reel gave you 0 XP. Please respawn in real life 🎮",
        "Reel #{n}. Somewhere, your goals are waiting at the bus stop 🚏",
        "Fun fact: that reel will not be in any exam. Or life ☁️"
    )

    private val badByType = mapOf(
        UserType.STUDENT to listOf(
            "Reel #{n}. Your syllabus just filed a missing person report 📚",
            "Board exam paper won't have memes. Just saying 📝",
            "{min} min gone. That was one full chapter, yaar 😩",
            "The topper is revising right now. You are… doing this 😶",
            "Teacher: \"Did you study?\"  You: \"I watched {n} reels.\" 🫠"
        ),
        UserType.KID to listOf(
            "Hey little one, {n} reels! Your toys are feeling lonely 🧸",
            "Go play outside! Real clouds like me are out there ☁️",
            "Homework done? Puff doubts it 👀",
            "Your eyes need a break more than you need this meme 🙈"
        ),
        UserType.ENGINEER to listOf(
            "Reel #{n}. Your code still has that bug 🐛",
            "Compiling… nope, that was just a meme 💻",
            "{min} min. You could have fixed 3 merge conflicts 🔧",
            "while (scrolling) { productivity-- } 🔁",
            "Stack Overflow misses you. Instagram doesn't need you 🧑‍💻"
        ),
        UserType.GAMER to listOf(
            "Reel #{n}. Zero XP. Even AFK players earn more 🎮",
            "You're grinding reels, not ranks 📉",
            "{min} min. That was 3 full matches, bro 🕹️",
            "Thumb stamina wasted on memes. Save it for clutch moments 👍",
            "Game over? No. Scroll over. Please 🛑"
        ),
        UserType.WORKER to listOf(
            "Reel #{n}. Your to-do list is texting \"hello?\" 📋",
            "Boss walking by in 3… 2… 😬",
            "{min} min. That meeting prep won't do itself 📊",
            "This reel will not appear in your appraisal. Sadly 💼"
        ),
        UserType.CHILL to listOf(
            "Reel #{n}. Chill is good. Too much chill = frozen brain 🧊",
            "Even clouds move on. You can too ☁️",
            "{min} min of \"just one more\". Classic 😌",
            "Puff says: water break? Walk? Anything? 🚶"
        )
    )

    private val goodCommon = listOf(
        "Ooh, a smart one! Brain +10 XP 🧠",
        "Now THIS is a good scroll. Puff is proud ☁️✨",
        "Learning detected. Respect 🫡",
        "That reel actually taught you something. Rare W! 🏆"
    )

    private val goodByType = mapOf(
        UserType.STUDENT to listOf("Topper move! That reel was basically revision 📖", "Study reel spotted. Future you says thanks 🎓"),
        UserType.KID to listOf("Wow, you learned something! High five ✋", "Smart kid alert! 🌟"),
        UserType.ENGINEER to listOf("Knowledge merged into main branch ✅", "Build successful. Brain upgraded 🛠️"),
        UserType.GAMER to listOf("Skill tree upgraded! +1 brain point 🎯", "Achievement unlocked: Actually Learned Something 🏅"),
        UserType.WORKER to listOf("Upskilling on reels? Puff approves 📈", "That's one for the appraisal 💼"),
        UserType.CHILL to listOf("Chill AND smart? Okay, legend 😎", "Relaxed learning. Nice combo ☁️")
    )

    private val neutralCommon = listOf(
        "Reel #{n}. Not bad, not great. Just… scrolling 😐",
        "Hmm. Puff can't decide if that was useful 🤔",
        "Reel #{n} done. Maybe the next one teaches something? 🙏",
        "{min} min so far today. Puff is watching ☁️",
        "Reel #{n}. Your thumb says hi 👋"
    )

    private val fastSkip = listOf(
        "Skipped in 1 second. Even the reel feels hurt 💔",
        "Speedrun scrolling is not a real sport 🏃",
        "You didn't even watch that one. Why are we here? 🫥"
    )

    fun lineFor(c: Context, n: Int, kind: Kind, dwellMs: Long): Line? {
        milestone(n)?.let { return Line(fill(it, c, n), shock = true) }
        val every = Stats.commentEvery(c)
        if (every == 0) return null
        val speak = kind == Kind.GOOD || n % every == 0
        if (!speak) return null
        if (kind == Kind.TIMEPASS && dwellMs < 1500L && Random.nextInt(3) == 0) {
            return Line(pick(fastSkip))
        }
        val type = Stats.userType(c)
        val pool = when (kind) {
            Kind.TIMEPASS -> {
                val mine = badByType[type] ?: emptyList()
                badCommon + mine + mine // your own type's jokes show up more often
            }
            Kind.GOOD -> goodCommon + (goodByType[type] ?: emptyList())
            Kind.NEUTRAL -> neutralCommon
        }
        return Line(fill(pick(pool), c, n))
    }

    private fun milestone(n: Int): String? = when {
        n == 10 -> "10 reels already! Warm-up complete 🔥"
        n == 25 -> "25 reels. That's a whole lecture's worth of time 😅"
        n == 50 -> "50 reels!! Puff needs to sit down 😵"
        n == 75 -> "75 reels. Your phone is warmer than your future plans 🔥📱"
        n == 100 -> "100 REELS. Achievement unlocked: Professional Scroller 🏆 (not a good one)"
        n > 100 && n % 50 == 0 -> "{n} reels. Puff has stopped counting emotionally 😶‍🌫️"
        else -> null
    }

    fun homeLine(c: Context): String {
        val total = Stats.total(c)
        val good = Stats.good(c)
        val bad = Stats.bad(c)
        return when {
            total == 0 -> "No reels yet today. Puff is proud (and a little bored) ☁️"
            total >= 100 -> "$total reels today… Puff is not okay 😵"
            good >= bad -> "Mostly smart scrolling today. Nice! 🧠"
            else -> "$bad timepass reels today. Puff saw everything 👀"
        }
    }

    private fun pick(pool: List<String>): String {
        if (pool.isEmpty()) return ""
        var s = pool[Random.nextInt(pool.size)]
        if (s == last && pool.size > 1) s = pool[(pool.indexOf(s) + 1) % pool.size]
        last = s
        return s
    }

    private fun fill(s: String, c: Context, n: Int): String =
        s.replace("{n}", n.toString()).replace("{min}", maxOf(1, Stats.minutes(c)).toString())
}
