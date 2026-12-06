package com.eka.puff

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

/**
 * The brain of Puff.
 * 1. Sees which app is open.
 * 2. If it's a Reels/Shorts screen, shows the little cloud at the top.
 * 3. When the screen's text changes a lot after a swipe -> new reel -> count +1.
 */
class ReelWatchService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var overlay: OverlayController? = null

    private var activePkg: String? = null
    private var inReels = false
    private var lastTick = 0L
    private var lastCountAt = 0L
    private var sawScroll = false
    private var checkPending = false

    /** Text of the last few reels, used to tell "same reel" from "new reel". */
    private val recent = ArrayDeque<Set<String>>()
    /** Strings that show on every reel (buttons like "Like", "Share"). We ignore these. */
    private val chrome = HashMap<String, Int>()

    private val checkRunnable = Runnable {
        checkPending = false
        try { check() } catch (e: Exception) { /* never crash the phone's accessibility */ }
    }

    private val ticker = object : Runnable {
        override fun run() {
            tickTime()
            if (inReels) handler.postDelayed(this, 5000L)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) leaveReels()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = OverlayController(this)
        ContextCompat.registerReceiver(
            this, screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        Stats.ensureToday(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> throttle(250L)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> if (Apps.isWatched(this, pkg)) {
                sawScroll = true
                debounce(650L)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> if (Apps.isWatched(this, pkg)) throttle(800L)
        }
    }

    private fun throttle(delay: Long) {
        if (checkPending) return
        checkPending = true
        handler.postDelayed(checkRunnable, delay)
    }

    private fun debounce(delay: Long) {
        handler.removeCallbacks(checkRunnable)
        checkPending = true
        handler.postDelayed(checkRunnable, delay)
    }

    private fun check() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) { leaveReels(); return }

        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        if (!Apps.isWatched(this, pkg)) {
            leaveReels()
            activePkg = null
            return
        }
        if (pkg != activePkg) {
            activePkg = pkg
            recent.clear()
            chrome.clear()
        }

        val snap = Scanner.scan(root, pkg)
        val reelsHere = snap.inReels || Apps.isReelOnly(pkg) || !Stats.smart(this)
        if (!reelsHere) { leaveReels(); return }

        enterReels()
        if (snap.texts.size < 2) return
        handle(snap.texts)
    }

    private fun handle(texts: Set<String>) {
        val content = texts.filter { (chrome[it] ?: 0) < 2 }.toSet()
        if (content.isEmpty()) return
        if (recent.any { similar(content, it) }) return      // same reel (or one you went back to)
        if (recent.isNotEmpty() && !sawScroll) return         // big change without a swipe = comments, menus…

        // ---- it's a new reel ----
        sawScroll = false
        texts.forEach { chrome[it] = (chrome[it] ?: 0) + 1 }
        recent.addLast(content)
        while (recent.size > 4) recent.removeFirst()

        val kind = Classifier.classify(texts)
        val now = SystemClock.elapsedRealtime()
        val dwell = if (lastCountAt == 0L) Long.MAX_VALUE else now - lastCountAt
        lastCountAt = now

        val n = Stats.addReel(this, kind)
        overlay?.onNewReel(n, kind, Roaster.lineFor(this, n, kind, dwell))
    }

    private fun similar(a: Set<String>, b: Set<String>): Boolean {
        val bb = b.filter { (chrome[it] ?: 0) < 2 }
        val m = minOf(a.size, bb.size)
        if (m == 0) return false
        val inter = bb.count { it in a }
        return inter.toDouble() / m >= 0.5
    }

    private fun enterReels() {
        if (inReels) return
        inReels = true
        sawScroll = true // first reel after opening Reels/Shorts should count
        lastTick = SystemClock.elapsedRealtime()
        overlay?.show()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 5000L)
    }

    private fun leaveReels() {
        if (!inReels) return
        tickTime()
        inReels = false
        handler.removeCallbacks(ticker)
        overlay?.hide()
    }

    private fun tickTime() {
        if (!inReels) return
        val now = SystemClock.elapsedRealtime()
        Stats.addMillis(this, minOf(now - lastTick, 20000L))
        lastTick = now
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        try { unregisterReceiver(screenReceiver) } catch (e: Exception) { }
        overlay?.hide()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
