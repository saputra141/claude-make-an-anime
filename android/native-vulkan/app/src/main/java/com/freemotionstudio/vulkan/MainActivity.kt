package com.freemotionstudio.vulkan

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private external fun nativeProbe(): String

    companion object {
        init { System.loadLibrary("freemotion_vulkan") }
        private const val BG = 0xFF080D18.toInt()
        private const val PANEL = 0xFF111B2C.toInt()
        private const val MUTED = 0xFF91A2BC.toInt()
        private const val TEXT = 0xFFEAF1FF.toInt()
        private const val CYAN = 0xFF50D9E8.toInt()
        private const val BLUE = 0xFF547BFF.toInt()
    }

    private lateinit var report: TextView
    private lateinit var scanButton: Button
    private lateinit var status: TextView
    private lateinit var gpuSummary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(dp(20), dp(22), dp(20), dp(24))
            addView(page)
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandMark = TextView(this).apply {
            text = "FM"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(BG)
            background = rounded(CYAN, 14)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }
        val brandText = column().apply {
            addView(label("FREE MOTION", 12f, CYAN, true))
            addView(label("STUDIO  /  ANDROID", 11f, MUTED, false).apply { setPadding(0, dp(3), 0, 0) })
        }
        brandRow.addView(brandMark)
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        brandRow.addView(label("BETA", 10f, CYAN, true).apply {
            background = rounded(0x223FDCE8, 30)
            setPadding(dp(11), dp(6), dp(11), dp(6))
        })
        page.addView(brandRow)

        page.addView(label("GPU CONTROL CENTER", 26f, TEXT, true).apply {
            setPadding(0, dp(30), 0, dp(5))
        })
        page.addView(label("Native hardware diagnostics powered by Vulkan", 13f, MUTED, false))

        val hero = card(0xFF14243A.toInt()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        hero.addView(label("DEVICE GRAPHICS", 11f, CYAN, true))
        hero.addView(label("Vulkan readiness", 21f, TEXT, true).apply {
            setPadding(0, dp(9), 0, dp(4))
        })
        hero.addView(label("Scan your phone to inspect its GPU, driver and supported queue families.", 13f, MUTED, false))
        val heroBottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(18), 0, 0)
        }
        status = label("●  WAITING FOR SCAN", 11f, 0xFFFFC76A.toInt(), true)
        heroBottom.addView(status, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroBottom.addView(label("VULKAN API", 10f, MUTED, true))
        hero.addView(heroBottom)
        page.addView(hero, margin(top = 22))

        scanButton = Button(this).apply {
            text = "  SCAN GPU  〉"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF06121C.toInt())
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(CYAN, 0xFF7CA8FF.toInt())
            ).apply { cornerRadius = dp(16).toFloat() }
            setPadding(dp(16), dp(7), dp(16), dp(7))
            setOnClickListener { scan() }
        }
        page.addView(scanButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)).apply {
            topMargin = dp(16)
        })

        page.addView(label("HARDWARE OVERVIEW", 11f, MUTED, true).apply {
            setPadding(0, dp(26), 0, dp(10))
        })
        val overview = card(PANEL).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        overview.addView(label("DETECTED GRAPHICS DEVICE", 10f, MUTED, true))
        gpuSummary = label("Not scanned yet", 16f, TEXT, true).apply {
            setPadding(0, dp(8), 0, 0)
        }
        overview.addView(gpuSummary)
        page.addView(overview)

        page.addView(label("DIAGNOSTIC REPORT", 11f, MUTED, true).apply {
            setPadding(0, dp(24), 0, dp(10))
        })
        val reportCard = card(0xFF0D1523.toInt()).apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        report = label("Your detailed Vulkan report will appear here after scanning.", 12f, 0xFFC8D5E8.toInt(), false).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        reportCard.addView(report)
        page.addView(reportCard)

        page.addView(label("Free Motion Studio  •  Native Vulkan diagnostics", 10f, MUTED, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, dp(8))
        })

        setContentView(scroll)
    }

    private fun scan() {
        scanButton.isEnabled = false
        scanButton.text = "SCANNING DEVICE..."
        status.text = "●  SCANNING HARDWARE"
        status.setTextColor(CYAN)
        report.text = "Querying Vulkan loader and physical device..."
        try {
            val result = nativeProbe()
            report.text = result
            val gpuLine = result.lineSequence().firstOrNull {
                it.contains("GPU", ignoreCase = true) ||
                    it.contains("device", ignoreCase = true)
            }
            gpuSummary.text = gpuLine?.trim()?.take(100) ?: "Scan completed — see diagnostic report"
            status.text = "●  SCAN COMPLETE"
            status.setTextColor(0xFF72E6AE.toInt())
        } catch (e: Exception) {
            val message = "Probe failed: ${e.message ?: e.javaClass.simpleName}"
            report.text = message
            gpuSummary.text = "Unable to read GPU information"
            status.text = "●  SCAN ERROR"
            status.setTextColor(0xFFFF7C86.toInt())
        } finally {
            scanButton.isEnabled = true
            scanButton.text = "  SCAN AGAIN  〉"
        }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card(color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(color, 20)
    }

    private fun rounded(color: Int, radius: Int = 18) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun margin(top: Int = 0) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
