package com.freemotionstudio.vulkan

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private external fun nativeProbe(): String

    companion object {
        init { System.loadLibrary("freemotion_vulkan") }
    }

    private lateinit var report: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF10141D.toInt())
        }
        val title = TextView(this).apply {
            text = "FREE MOTION STUDIO"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "Native Vulkan · Device diagnostics"
            textSize = 14f
            setTextColor(0xFF9FB0C8.toInt())
            setPadding(0, 8, 0, 18)
        }
        val refresh = Button(this).apply {
            text = "SCAN GPU / VULKAN"
            setOnClickListener { scan() }
        }
        report = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFE3EAF5.toInt())
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(0, 20, 0, 24)
            text = "Tekan SCAN GPU / VULKAN untuk memeriksa perangkat."
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(refresh, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val scroll = ScrollView(this).apply { addView(report) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun scan() {
        report.text = try { nativeProbe() } catch (e: Exception) {
            "Probe gagal: ${e.message ?: e.javaClass.simpleName}"
        }
    }
}
