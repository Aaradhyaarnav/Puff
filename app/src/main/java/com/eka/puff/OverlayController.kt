package com.eka.puff

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/** The tiny floating pill at the top of the screen + the speech bubble under it. */
class OverlayController(private val service: AccessibilityService) {

    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val density = service.resources.displayMetrics.density

    private val root: View = LayoutInflater.from(service).inflate(R.layout.overlay_pill, null)
    private val pill: LinearLayout = root.findViewById(R.id.pill)
    private val mascot: ImageView = root.findViewById(R.id.mascot)
    private val count: TextView = root.findViewById(R.id.count)
    private val bubble: TextView = root.findViewById(R.id.bubble)
    private var attached = false

    private val hideBubble = Runnable {
        bubble.animate().alpha(0f).setDuration(180).withEndAction {
            bubble.visibility = View.GONE
            setMood(Kind.NEUTRAL, false)
        }.start()
    }

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        x = Stats.overlayX(service)
        y = Stats.overlayY(service, statusBarHeight() + dp(4))
    }

    init {
        setMood(Kind.NEUTRAL, false)
        bubble.visibility = View.GONE
        setupTouch()
    }

    fun show() {
        count.text = Stats.total(service).toString()
        if (attached) return
        try {
            wm.addView(root, params)
            attached = true
            root.alpha = 0f
            root.animate().alpha(1f).setDuration(220).start()
        } catch (e: Exception) { }
    }

    fun hide() {
        handler.removeCallbacks(hideBubble)
        bubble.visibility = View.GONE
        if (!attached) return
        try { wm.removeView(root) } catch (e: Exception) { }
        attached = false
    }

    fun onNewReel(n: Int, kind: Kind, line: Line?) {
        count.text = n.toString()
        pop()
        if (line != null) {
            setMood(kind, line.shock)
            showBubble(line.text, kind)
        }
    }

    private fun showBubble(text: String, kind: Kind) {
        val (fillColor, strokeColor, textColor) = when (kind) {
            Kind.GOOD -> Triple(0xFFE9FBF1.toInt(), 0xFFA8E6C4.toInt(), 0xFF1E7A4E.toInt())
            Kind.TIMEPASS -> Triple(0xFFFFF0F0.toInt(), 0xFFFFC2C2.toInt(), 0xFFB23A3A.toInt())
            Kind.NEUTRAL -> Triple(0xFFFFFFFF.toInt(), 0xFFDCE8FF.toInt(), 0xFF23314D.toInt())
        }
        bubble.text = text
        bubble.setTextColor(textColor)
        bubble.background = rounded(fillColor, strokeColor, 16)
        bubble.animate().cancel()
        bubble.alpha = 0f
        bubble.visibility = View.VISIBLE
        bubble.animate().alpha(1f).setDuration(180).start()
        handler.removeCallbacks(hideBubble)
        handler.postDelayed(hideBubble, 4200L)
    }

    private fun pop() {
        pill.animate().cancel()
        pill.scaleX = 1.2f
        pill.scaleY = 1.2f
        pill.animate().scaleX(1f).scaleY(1f).setDuration(280)
            .setInterpolator(OvershootInterpolator()).start()
    }

    private fun setMood(kind: Kind, shock: Boolean) {
        val fillColor: Int
        val strokeColor: Int
        when (kind) {
            Kind.GOOD -> { fillColor = 0xFFE9FBF1.toInt(); strokeColor = 0xFFA8E6C4.toInt() }
            Kind.TIMEPASS -> { fillColor = 0xFFFFF0F0.toInt(); strokeColor = 0xFFFFC2C2.toInt() }
            Kind.NEUTRAL -> { fillColor = 0xFFFFFFFF.toInt(); strokeColor = 0xFFDCE8FF.toInt() }
        }
        pill.background = rounded(fillColor, strokeColor, 100)
        mascot.setImageResource(
            when {
                shock -> R.drawable.mascot_shock
                kind == Kind.TIMEPASS -> R.drawable.mascot_judge
                else -> R.drawable.mascot_happy
            }
        )
    }

    private fun onTap() {
        if (bubble.visibility == View.VISIBLE) {
            handler.removeCallbacks(hideBubble)
            hideBubble.run()
            return
        }
        val text = "Today: ${Stats.total(service)} reels\n" +
            "🧠 ${Stats.good(service)} smart  ·  🤡 ${Stats.bad(service)} timepass\n" +
            "⏱ about ${Stats.minutes(service)} min in reels"
        setMood(Kind.NEUTRAL, false)
        showBubble(text, Kind.NEUTRAL)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTouch() {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        pill.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = params.x; startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    if (moved && attached) {
                        params.x = startX + dx.toInt()
                        params.y = (startY + dy.toInt()).coerceAtLeast(0)
                        try { wm.updateViewLayout(root, params) } catch (ex: Exception) { }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) Stats.saveOverlayPos(service, params.x, params.y) else onTap()
                    true
                }
                else -> false
            }
        }
    }

    private fun rounded(fillColor: Int, strokeColor: Int, radiusDp: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(fillColor)
        setStroke(dp(1), strokeColor)
    }

    private fun dp(v: Int): Int = (v * density).toInt()

    private fun statusBarHeight(): Int {
        val id = service.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) service.resources.getDimensionPixelSize(id) else dp(24)
    }
}
