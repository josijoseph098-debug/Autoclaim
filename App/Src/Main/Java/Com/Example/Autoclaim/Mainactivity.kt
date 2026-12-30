package com.example.autoclaim

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.parseColor("#0F1720")
    private val card = Color.parseColor("#1B2633")
    private val accent = Color.parseColor("#2ECC71")
    private val muted = Color.parseColor("#8FA3B8")
    private val chipOff = Color.parseColor("#2A3949")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, r: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(r).toFloat()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val prefs = getSharedPreferences("claim", MODE_PRIVATE)
        val saved = prefs.getStringSet("amounts", setOf("20", "50", "100")) ?: emptySet()

        val quick = listOf("20", "50", "100")
        val selected = quick.filter { it in saved }.toMutableSet()

        fun title(t: String, size: Float, color: Int) = TextView(this).apply {
            text = t
            textSize = size
            setTextColor(color)
            typeface = Typeface.DEFAULT_BOLD
        }

        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quick.forEach { amt ->
            val chip = TextView(this).apply {
                text = "$amt birr"
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(14), dp(8), dp(14))
                typeface = Typeface.DEFAULT_BOLD
            }
            fun paint() {
                val on = amt in selected
                chip.background = round(if (on) accent else chipOff, 14)
                chip.setTextColor(if (on) Color.BLACK else Color.WHITE)
            }
            paint()
            chip.setOnClickListener {
                if (amt in selected) selected.remove(amt) else selected.add(amt)
                paint()
            }
            chipRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            })
        }

        val custom = EditText(this).apply {
            hint = "Other amounts, e.g. 10,200"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            background = round(chipOff, 14)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setText(saved.filter { it !in quick }.joinToString(","))
        }

        val save = Button(this).apply {
            text = "Save"
            setTextColor(Color.BLACK)
            isAllCaps = false
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            background = round(accent, 16)
            setOnClickListener {
                val extra = custom.text.toString().split(",")
                    .map { it.trim() }.filter { it.isNotEmpty() }
                val set = selected + extra
                prefs.edit().putStringSet("amounts", set).apply()
                Toast.makeText(context, "Saved: $set", Toast.LENGTH_SHORT).show()
            }
        }

        val access = Button(this).apply {
            text = "Turn on in Accessibility settings"
            setTextColor(accent)
            isAllCaps = false
            background = round(Color.TRANSPARENT, 16).apply {
                setStroke(dp(2), accent)
            }
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val start = Button(this).apply {
            isAllCaps = false
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            fun paint() {
                val on = prefs.getBoolean("running", false)
                text = if (on) "Stop" else "Start"
                setTextColor(if (on) Color.WHITE else Color.BLACK)
                background = round(if (on) Color.parseColor("#E74C3C") else accent, 16)
            }
            paint()
            setOnClickListener {
                val on = !prefs.getBoolean("running", false)
                val extra = custom.text.toString().split(",")
                    .map { it.trim() }.filter { it.isNotEmpty() }
                prefs.edit()
                    .putStringSet("amounts", selected + extra)
                    .putBoolean("running", on).apply()
                paint()
                Toast.makeText(context, if (on) "Started" else "Stopped", Toast.LENGTH_SHORT).show()
            }
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(card, 20)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(title("Amounts to claim", 16f, Color.WHITE))
            addView(TextView(context).apply {
                text = "Any other amount, like a 2 birr decoy, is skipped."
                setTextColor(muted)
                textSize = 13f
                setPadding(0, dp(4), 0, dp(12))
            })
            addView(chipRow)
            addView(custom, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(20), dp(48), dp(20), dp(20))
            addView(title("Auto Claim", 28f, Color.WHITE))
            addView(TextView(context).apply {
                text = "Taps Claim the instant it appears"
                setTextColor(muted)
                textSize = 14f
                setPadding(0, dp(4), 0, dp(24))
            })
            addView(panel)
            addView(start, LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(20) })
            addView(save, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(20) })
            addView(access, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(12) })
        }

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
