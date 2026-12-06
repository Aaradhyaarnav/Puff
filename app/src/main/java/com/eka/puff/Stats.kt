package com.eka.puff

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Kind { GOOD, TIMEPASS, NEUTRAL }

enum class UserType(val title: String, val emoji: String) {
    STUDENT("Student", "🎒"),
    KID("Kid", "🧸"),
    ENGINEER("Engineer", "🛠️"),
    GAMER("Gamer", "🎮"),
    WORKER("Working pro", "💼"),
    CHILL("Just chilling", "🛋️")
}

/** All counts live in one small SharedPreferences file. Nothing leaves the phone. */
object Stats {
    fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences("puff", Context.MODE_PRIVATE)

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Starts a fresh count every new day and keeps the last 6 days for the chart. */
    fun ensureToday(c: Context) {
        val p = prefs(c)
        val t = todayKey()
        val d = p.getString("day", null)
        if (d == t) return
        val e = p.edit()
        if (d != null) {
            val hist = history(c).toMutableList()
            hist.add(d to p.getInt("total", 0))
            while (hist.size > 6) hist.removeAt(0)
            e.putString("hist", hist.joinToString(";") { "${it.first}=${it.second}" })
        }
        e.putString("day", t)
            .putInt("total", 0).putInt("good", 0).putInt("bad", 0).putInt("neutral", 0)
            .putLong("ms", 0L)
            .apply()
    }

    fun history(c: Context): List<Pair<String, Int>> {
        val raw = prefs(c).getString("hist", "") ?: ""
        return raw.split(";").mapNotNull { part ->
            val kv = part.split("=")
            if (kv.size == 2) kv[1].toIntOrNull()?.let { kv[0] to it } else null
        }
    }

    fun total(c: Context): Int { ensureToday(c); return prefs(c).getInt("total", 0) }
    fun good(c: Context): Int = prefs(c).getInt("good", 0)
    fun bad(c: Context): Int = prefs(c).getInt("bad", 0)
    fun neutral(c: Context): Int = prefs(c).getInt("neutral", 0)
    fun minutes(c: Context): Int = (prefs(c).getLong("ms", 0L) / 60000L).toInt()

    fun addReel(c: Context, kind: Kind): Int {
        ensureToday(c)
        val p = prefs(c)
        val n = p.getInt("total", 0) + 1
        val key = when (kind) {
            Kind.GOOD -> "good"
            Kind.TIMEPASS -> "bad"
            Kind.NEUTRAL -> "neutral"
        }
        p.edit().putInt("total", n).putInt(key, p.getInt(key, 0) + 1).apply()
        return n
    }

    fun addMillis(c: Context, ms: Long) {
        if (ms <= 0L) return
        ensureToday(c)
        val p = prefs(c)
        p.edit().putLong("ms", p.getLong("ms", 0L) + ms).apply()
    }

    fun resetToday(c: Context) {
        prefs(c).edit()
            .putInt("total", 0).putInt("good", 0).putInt("bad", 0).putInt("neutral", 0)
            .putLong("ms", 0L)
            .apply()
    }

    // ---- settings ----
    fun userType(c: Context): UserType =
        runCatching { UserType.valueOf(prefs(c).getString("type", "STUDENT") ?: "STUDENT") }
            .getOrDefault(UserType.STUDENT)

    fun setUserType(c: Context, t: UserType) = prefs(c).edit().putString("type", t.name).apply()

    /** 1 = every reel, 3 = every 3rd, 5 = every 5th, 0 = milestones only */
    fun commentEvery(c: Context): Int = prefs(c).getInt("every", 1)
    fun setCommentEvery(c: Context, v: Int) = prefs(c).edit().putInt("every", v).apply()

    fun smart(c: Context): Boolean = prefs(c).getBoolean("smart", true)
    fun setSmart(c: Context, v: Boolean) = prefs(c).edit().putBoolean("smart", v).apply()

    fun appOn(c: Context, key: String): Boolean = prefs(c).getBoolean("app_$key", true)
    fun setAppOn(c: Context, key: String, v: Boolean) = prefs(c).edit().putBoolean("app_$key", v).apply()

    fun overlayX(c: Context): Int = prefs(c).getInt("ox", 0)
    fun overlayY(c: Context, default: Int): Int = prefs(c).getInt("oy", default)
    fun saveOverlayPos(c: Context, x: Int, y: Int) = prefs(c).edit().putInt("ox", x).putInt("oy", y).apply()
}
