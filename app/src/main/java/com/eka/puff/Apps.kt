package com.eka.puff

import android.content.Context

/**
 * Which apps Puff watches.
 * reelHints = parts of view IDs that only exist on the Reels / Shorts screen.
 * reelOnly  = the whole app is short videos, so every screen counts.
 */
data class AppGroup(
    val key: String,
    val title: String,
    val pkgs: Set<String>,
    val reelHints: List<String>,
    val reelOnly: Boolean
)

object Apps {
    val groups = listOf(
        AppGroup(
            "instagram", "Instagram Reels",
            setOf("com.instagram.android", "com.instagram.lite"),
            listOf("clips_viewer", "clips_video", "clips_ufi", "clips_media", "clips_single", "clips_item"),
            false
        ),
        AppGroup(
            "youtube", "YouTube Shorts",
            setOf("com.google.android.youtube"),
            listOf("reel_recycler", "reel_player", "reel_watch", "reel_time_bar", "reel_main", "shorts_"),
            false
        ),
        AppGroup(
            "snapchat", "Snapchat Spotlight",
            setOf("com.snapchat.android"),
            listOf("spotlight"),
            false
        ),
        AppGroup(
            "others", "Moj, Josh, ShareChat & more",
            setOf(
                "in.mohalla.video", "in.mohalla.sharechat", "com.eterno.shortvideos",
                "com.next.innovation.takatak", "io.chingari.app"
            ),
            emptyList(),
            true
        )
    )

    private val byPkg: Map<String, AppGroup> =
        groups.flatMap { g -> g.pkgs.map { it to g } }.toMap()

    fun isWatched(c: Context, pkg: String): Boolean {
        val g = byPkg[pkg] ?: return false
        return Stats.appOn(c, g.key)
    }

    fun isReelOnly(pkg: String): Boolean = byPkg[pkg]?.reelOnly == true

    fun hints(pkg: String): List<String> = byPkg[pkg]?.reelHints ?: emptyList()
}
