package com.eka.puff

import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var heroMascot: ImageView
    private lateinit var heroLine: TextView
    private lateinit var statusCard: MaterialCardView
    private lateinit var statusTitle: TextView
    private lateinit var statusBody: TextView
    private lateinit var enableBtn: MaterialButton
    private lateinit var appInfoBtn: MaterialButton
    private lateinit var todayCount: TextView
    private lateinit var todayTime: TextView
    private lateinit var goodNum: TextView
    private lateinit var badNum: TextView
    private lateinit var otherNum: TextView
    private lateinit var weekBars: LinearLayout

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refresh() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        heroMascot = findViewById(R.id.heroMascot)
        heroLine = findViewById(R.id.heroLine)
        statusCard = findViewById(R.id.statusCard)
        statusTitle = findViewById(R.id.statusTitle)
        statusBody = findViewById(R.id.statusBody)
        enableBtn = findViewById(R.id.enableBtn)
        appInfoBtn = findViewById(R.id.appInfoBtn)
        todayCount = findViewById(R.id.todayCount)
        todayTime = findViewById(R.id.todayTime)
        goodNum = findViewById(R.id.goodNum)
        badNum = findViewById(R.id.badNum)
        otherNum = findViewById(R.id.otherNum)
        weekBars = findViewById(R.id.weekBars)

        buildTypeChips()
        buildFreqChips()
        buildAppSwitches()

        enableBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        appInfoBtn.setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        }
        findViewById<TextView>(R.id.resetBtn).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Reset today's count?")
                .setMessage("Puff will forget today's reels. (Puff will still remember in its heart.)")
                .setPositiveButton("Reset") { _, _ -> Stats.resetToday(this) }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        Stats.ensureToday(this)
        Stats.prefs(this).registerOnSharedPreferenceChangeListener(prefListener)
        refresh()
    }

    override fun onPause() {
        Stats.prefs(this).unregisterOnSharedPreferenceChangeListener(prefListener)
        super.onPause()
    }

    private fun refresh() {
        val on = isServiceOn()
        if (on) {
            statusCard.setCardBackgroundColor(0xFFE9FBF1.toInt())
            statusCard.strokeColor = 0xFFBDEBD2.toInt()
            statusTitle.text = "Puff is awake ☁️"
            statusBody.text = "Open Instagram Reels or YouTube Shorts. Puff will pop up at the top of your screen.\nTap the pill for today's stats. Drag it to move it."
            enableBtn.text = "Accessibility settings"
            appInfoBtn.visibility = View.GONE
        } else {
            statusCard.setCardBackgroundColor(0xFFFFF7E6.toInt())
            statusCard.strokeColor = 0xFFFFE2A8.toInt()
            statusTitle.text = "Puff is asleep 😴"
            statusBody.text = "1. Tap \"Wake up Puff\".\n2. Find Puff in the list (maybe under \"Downloaded apps\") and turn it on.\n\nIf Android says \"Restricted setting\": tap \"Open App info\" → ⋮ (top right) → \"Allow restricted settings\", then try again."
            enableBtn.text = "Wake up Puff"
            appInfoBtn.visibility = View.VISIBLE
        }

        val total = Stats.total(this)
        val good = Stats.good(this)
        val bad = Stats.bad(this)
        todayCount.text = total.toString()
        goodNum.text = good.toString()
        badNum.text = bad.toString()
        otherNum.text = Stats.neutral(this).toString()
        todayTime.text = "⏱ about ${Stats.minutes(this)} min in Reels & Shorts today"
        heroLine.text = Roaster.homeLine(this)
        heroMascot.setImageResource(
            when {
                !on -> R.drawable.mascot_sleep
                total >= 50 -> R.drawable.mascot_shock
                bad > good && total >= 5 -> R.drawable.mascot_judge
                else -> R.drawable.mascot_happy
            }
        )
        drawWeek(total)
    }

    private fun drawWeek(todayTotal: Int) {
        weekBars.removeAllViews()
        val days = Stats.history(this).takeLast(6) + (Stats.todayKey() to todayTotal)
        val max = maxOf(1, days.maxOf { it.second })
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("EEE", Locale.US)
        days.forEachIndexed { i, (date, value) ->
            val isToday = i == days.lastIndex
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            }
            val num = TextView(this).apply {
                text = value.toString()
                textSize = 11f
                setTextColor(getColor(R.color.sub))
                gravity = Gravity.CENTER
            }
            val bar = View(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(if (isToday) getColor(R.color.accent) else 0xFFCFE0FF.toInt())
                }
                layoutParams = LinearLayout.LayoutParams(dp(18), maxOf(dp(4), dp(70) * value / max)).apply {
                    topMargin = dp(4); bottomMargin = dp(4)
                }
            }
            val label = TextView(this).apply {
                text = if (isToday) "Today" else runCatching { outFmt.format(inFmt.parse(date)!!) }.getOrDefault("")
                textSize = 11f
                setTextColor(getColor(if (isToday) R.color.accent else R.color.sub))
                gravity = Gravity.CENTER
            }
            col.addView(num); col.addView(bar); col.addView(label)
            weekBars.addView(col)
        }
    }

    private fun buildTypeChips() {
        val group = findViewById<ChipGroup>(R.id.typeGroup)
        group.isSingleSelection = true
        group.isSelectionRequired = true
        val current = Stats.userType(this)
        UserType.values().forEach { t ->
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = "${t.emoji} ${t.title}"
                isCheckable = true
                isCheckedIconVisible = false
                isChecked = t == current
                setOnCheckedChangeListener { _, checked -> if (checked) Stats.setUserType(this@MainActivity, t) }
            }
            group.addView(chip)
        }
    }

    private fun buildFreqChips() {
        val group = findViewById<ChipGroup>(R.id.freqGroup)
        group.isSingleSelection = true
        group.isSelectionRequired = true
        val current = Stats.commentEvery(this)
        listOf(1 to "Every reel", 3 to "Every 3rd", 5 to "Every 5th", 0 to "Milestones only").forEach { (v, label) ->
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = label
                isCheckable = true
                isCheckedIconVisible = false
                isChecked = v == current
                setOnCheckedChangeListener { _, checked -> if (checked) Stats.setCommentEvery(this@MainActivity, v) }
            }
            group.addView(chip)
        }
    }

    private fun buildAppSwitches() {
        val box = findViewById<LinearLayout>(R.id.appsBox)
        Apps.groups.forEach { g ->
            box.addView(MaterialSwitch(this).apply {
                text = g.title
                textSize = 15f
                setTextColor(getColor(R.color.ink))
                isChecked = Stats.appOn(this@MainActivity, g.key)
                minHeight = dp(48)
                setOnCheckedChangeListener { _, c -> Stats.setAppOn(this@MainActivity, g.key, c) }
            })
        }
        val smart = findViewById<MaterialSwitch>(R.id.smartSwitch)
        smart.isChecked = Stats.smart(this)
        smart.setOnCheckedChangeListener { _, c -> Stats.setSmart(this, c) }
    }

    private fun isServiceOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val me = ComponentName(this, ReelWatchService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
