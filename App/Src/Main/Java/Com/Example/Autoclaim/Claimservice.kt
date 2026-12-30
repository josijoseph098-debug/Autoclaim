package com.example.autoclaim

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ClaimService : AccessibilityService() {
    private var allowed: Set<String> = setOf("20", "50", "100")
    private var running = false
    private var busy = false
    private var lastClickAt = 0L

    private val labels = listOf("Claim", "ክሌም", "ይውሰዱ", "ውሰድ", "ይውሰድ")
    private val numberRegex = Regex("\\d+")
    private val moneyRegex = Regex("(\\d+)\\s*(birr|etb|br)?", RegexOption.IGNORE_CASE)

    private val prefs by lazy { getSharedPreferences("claim", MODE_PRIVATE) }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        loadSettings()
    }

    override fun onServiceConnected() {
        loadSettings()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun loadSettings() {
        running = prefs.getBoolean("running", false)
        allowed = prefs.getStringSet("amounts", setOf("20", "50", "100")) ?: emptySet()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!running || busy) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickAt < 400) return

        val root = rootInActiveWindow ?: return
        busy = true
        try {
            for (label in labels) {
                for (button in root.findAccessibilityNodeInfosByText(label)) {
                    val amounts = amountsNear(button)
                    if (amounts.isEmpty() || !amounts.all { it in allowed }) continue
                    if (clickNode(button)) {
                        lastClickAt = SystemClock.elapsedRealtime()
                        Log.d("ClaimService", "Clicked $amounts in ${lastClickAt - now} ms")
                        return
                    }
                }
            }
        } finally {
            busy = false
        }
    }

    private fun amountsNear(button: AccessibilityNodeInfo): Set<String> {
        var p: AccessibilityNodeInfo? = button
        var depth = 0
        while (p != null && depth < 5) {
            val sb = StringBuilder()
            collectText(p, sb)
            val text = sb.toString()
            val money = moneyRegex.findAll(text).map { it.groupValues[1] }.toSet()
            if (money.isNotEmpty()) return money
            val nums = numberRegex.findAll(text).map { it.value }.toSet()
            if (nums.isNotEmpty()) return nums
            p = p.parent
            depth++
        }
        return emptySet()
    }

    private fun collectText(node: AccessibilityNodeInfo, sb: StringBuilder) {
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectText(it, sb) }
        }
    }

    private fun clickNode(node: AccessibilityNodeInfo?): Boolean {
        var n = node
        while (n != null) {
            if (n.isClickable) {
                return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            n = n.parent
        }
        return false
    }

    override fun onInterrupt() {}
}
