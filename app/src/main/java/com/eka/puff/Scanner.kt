package com.eka.puff

import android.view.accessibility.AccessibilityNodeInfo

/** Walks the screen once: finds out if we are on a Reels/Shorts screen and grabs visible text. */
object Scanner {
    data class Snap(val inReels: Boolean, val texts: Set<String>)

    private const val MAX_NODES = 900

    fun scan(root: AccessibilityNodeInfo, pkg: String): Snap {
        val hints = Apps.hints(pkg)
        var inReels = false
        val texts = HashSet<String>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < MAX_NODES) {
            val n = stack.removeLast()
            visited++
            val visible = n.isVisibleToUser
            if (!inReels && visible) {
                val id = n.viewIdResourceName
                if (id != null && hints.any { id.contains(it, ignoreCase = true) }) inReels = true
            }
            if (visible) {
                add(texts, n.text)
                add(texts, n.contentDescription)
            }
            for (i in 0 until n.childCount) {
                val child = try { n.getChild(i) } catch (e: Exception) { null }
                if (child != null) stack.addLast(child)
            }
        }
        return Snap(inReels, texts)
    }

    private fun add(set: MutableSet<String>, cs: CharSequence?) {
        if (cs == null) return
        val s = cs.toString().replace('\n', ' ').trim()
        if (s.length in 2..400) set.add(s.take(160))
    }
}
