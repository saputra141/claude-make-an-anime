package com.freemotionstudio.vulkan

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private external fun nativeProbe(): String
    companion object {
        init { System.loadLibrary("freemotion_vulkan") }
        private const val BG = 0xFF080D18.toInt()
        private const val PANEL = 0xFF111B2C.toInt()
        private const val MUTED = 0xFF91A2BC.toInt()
        private const val TEXT = 0xFFEAF1FF.toInt()
        private const val CYAN = 0xFF50D9E8.toInt()
        private const val GREEN = 0xFF72E6AE.toInt()
    }

    private val io = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var server: EditText
    private lateinit var prompt: EditText
    private lateinit var workflow: EditText
    private lateinit var connectionStatus: TextView
    private lateinit var activityStatus: TextView
    private lateinit var gpuReport: TextView
    private lateinit var connectButton: Button
    private lateinit var generateButton: Button
    private var connected = false
    private var selectedTab = "CREATE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility = 0
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
        }
        val mark = label("FM", 17f, BG, true).apply {
            gravity = Gravity.CENTER; background = rounded(CYAN, 14)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        val brand = column().apply {
            addView(label("FREE MOTION", 13f, TEXT, true))
            addView(label("AI STUDIO  •  ANDROID", 10f, MUTED, false))
        }
        header.addView(mark); header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("COMFYUI SERVER", 10f, GREEN, true).apply {
            background = rounded(0x2238D99B, 20); setPadding(dp(10), dp(7), dp(10), dp(7))
        })
        root.addView(header)
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(dp(12), dp(4), dp(12), dp(10))
        }
        val tabButtons = mutableMapOf<String, Button>()
        listOf("CREATE", "MODELS", "GPU").forEach { name ->
            val b = Button(this).apply {
                text = name; isAllCaps = false; textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (name == selectedTab) BG else MUTED)
                background = rounded(if (name == selectedTab) CYAN else PANEL, 12)
                setOnClickListener {
                    selectedTab = name
                    tabButtons.forEach { (tab, button) ->
                        button.setTextColor(if (tab == selectedTab) BG else MUTED)
                        button.background = rounded(if (tab == selectedTab) CYAN else PANEL, 12)
                    }
                    showTab()
                }
            }
            tabButtons[name] = b
            tabs.addView(b, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                marginStart = dp(4); marginEnd = dp(4)
            })
        }
        root.addView(tabs)
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        content = column().apply { setPadding(dp(18), dp(8), dp(18), dp(28)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        showTab()
    }

    private fun showTab() {
        content.removeAllViews()
        when (selectedTab) {
            "CREATE" -> createScreen()
            "MODELS" -> modelsScreen()
            else -> gpuScreen()
        }
    }

    private fun createScreen() {
        content.addView(label("AI CREATION WORKSPACE", 23f, TEXT, true))
        content.addView(label("Create images and video through your own ComfyUI server.", 13f, MUTED, false).apply { setPadding(0, dp(6), 0, dp(18)) })
        section("1  •  LOCAL GENERATION SERVER")
        server = edit("http://192.168.1.10:8188", false)
        content.addView(server)
        connectionStatus = label("●  NOT CONNECTED", 11f, 0xFFFFC76A.toInt(), true).apply { setPadding(0, dp(10), 0, dp(8)) }
        content.addView(connectionStatus)
        connectButton = actionButton("TEST CONNECTION")
        connectButton.setOnClickListener { testConnection() }
        content.addView(connectButton, matchTop(8))
        section("2  •  PROMPT")
        prompt = edit("A cinematic scene, detailed lighting, smooth camera movement...", true)
        prompt.minLines = 4
        content.addView(prompt)
        section("3  •  COMFYUI API WORKFLOW")
        content.addView(label("Paste an API-format workflow exported from ComfyUI (Save → API Format). Put the text prompt in a node value as \"__PROMPT__\".", 12f, MUTED, false))
        workflow = edit("", true).apply {
            minLines = 7
            typeface = Typeface.MONOSPACE
            textSize = 11f
            hint = "Paste workflow JSON here..."
        }
        content.addView(workflow, matchTop(8))
        val load = secondaryButton("LOAD WORKFLOW JSON FILE")
        load.setOnClickListener {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
            }
            startActivityForResult(i, 42)
        }
        content.addView(load, matchTop(8))
        generateButton = actionButton("GENERATE")
        generateButton.setOnClickListener { submitWorkflow() }
        content.addView(generateButton, matchTop(16))
        activityStatus = label("Ready. Connect to your own ComfyUI server to begin.", 12f, MUTED, false).apply {
            setPadding(0, dp(14), 0, dp(8)); setTextIsSelectable(true)
        }
        content.addView(activityStatus)
        val note = card(PANEL).apply { setPadding(dp(14), dp(14), dp(14), dp(14)) }
        note.addView(label("FREE LOCAL POLICY", 11f, CYAN, true))
        note.addView(label("This app sends jobs only to the server address you enter. It has no paid API fallback. Model files and ComfyUI must already be installed on that server.", 12f, MUTED, false).apply { setPadding(0, dp(7), 0, 0) })
        content.addView(note, matchTop(14))
    }

    private fun modelsScreen() {
        content.addView(label("MODEL MANAGER", 24f, TEXT, true))
        content.addView(label("Live inventory from your connected ComfyUI server.", 13f, MUTED, false).apply { setPadding(0, dp(6), 0, dp(12)) })
        val address = edit("http://192.168.1.10:8188", false)
        content.addView(address)
        val result = label("Not scanned. Connect to a ComfyUI server and refresh.", 12f, MUTED, false).apply {
            setPadding(0, dp(14), 0, 0); typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
        }
        val refresh = actionButton("SCAN INSTALLED MODELS")
        refresh.setOnClickListener {
            refresh.isEnabled = false
            result.text = "Scanning model folders..."
            io.execute {
                val base = address.text.toString().trim().trimEnd('/')
                val folders = listOf("checkpoints", "diffusion_models", "loras", "vae", "text_encoders", "clip", "controlnet", "upscale_models", "embeddings", "hypernetworks", "unet")
                val report = StringBuilder("COMFYUI MODEL INVENTORY\n")
                var success = 0
                for (folder in folders) {
                    try {
                        val data = org.json.JSONArray(request("$base/models/$folder", "GET"))
                        if (data.length() > 0) {
                            success++
                            report.append("\n").append(folder.uppercase()).append(" (").append(data.length()).append(")\n")
                            for (i in 0 until data.length()) report.append(" • ").append(data.optString(i)).append("\n")
                        }
                    } catch (_: Exception) { }
                }
                if (success == 0) report.append("\nNo model folders returned. Check server URL, ComfyUI availability and API access.")
                runOnUiThread {
                    result.text = report.toString()
                    refresh.isEnabled = true
                }
            }
        }
        content.addView(refresh, matchTop(10))
        content.addView(result, matchTop(12))
        val note = card(PANEL).apply { setPadding(dp(14), dp(14), dp(14), dp(14)) }
        note.addView(label("MODEL SAFETY", 11f, CYAN, true))
        note.addView(label("This inventory reads model filenames from ComfyUI. It does not download, delete or install files yet. Model downloads require trusted source URLs, license checks and storage-space handling.", 12f, MUTED, false).apply { setPadding(0, dp(7), 0, 0) })
        content.addView(note, matchTop(16))
    }

    private fun gpuScreen() {
        content.addView(label("GPU CONTROL CENTER", 24f, TEXT, true))
        content.addView(label("Native hardware diagnostics powered by Vulkan", 13f, MUTED, false).apply { setPadding(0, dp(6), 0, dp(18)) })
        val scan = actionButton("SCAN GPU")
        scan.setOnClickListener {
            scan.isEnabled = false
            gpuReport.text = "Scanning..."
            io.execute {
                val result = try { nativeProbe() } catch (e: Exception) { "Probe failed: ${e.message}" }
                runOnUiThread { gpuReport.text = result; scan.isEnabled = true }
            }
        }
        content.addView(scan)
        gpuReport = label("Press SCAN GPU to inspect the Vulkan device.", 12f, TEXT, false).apply {
            typeface = Typeface.MONOSPACE; setTextIsSelectable(true); setPadding(0, dp(16), 0, 0)
        }
        content.addView(gpuReport)
    }

    private fun testConnection() {
        val base = server.text.toString().trim().trimEnd('/')
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            connectionStatus.text = "Enter a valid http:// or https:// address"; return
        }
        connectButton.isEnabled = false
        connectionStatus.text = "●  CONNECTING..."
        io.execute {
            try {
                val result = request("$base/system_stats", "GET")
                runOnUiThread {
                    connected = true
                    connectionStatus.text = "●  CONNECTED — COMFYUI RESPONDED"
                    connectionStatus.setTextColor(GREEN)
                    activityStatus.text = "Server reachable. You can submit an API workflow."
                    connectButton.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    connected = false
                    connectionStatus.text = "●  CONNECTION FAILED: ${e.message}"
                    connectionStatus.setTextColor(0xFFFF7C86.toInt())
                    connectButton.isEnabled = true
                }
            }
        }
    }

    private fun submitWorkflow() {
        val base = server.text.toString().trim().trimEnd('/')
        val p = prompt.text.toString().trim()
        val raw = workflow.text.toString().trim()
        if (p.isEmpty() || raw.isEmpty()) {
            activityStatus.text = "Add a prompt and an API workflow first."; return
        }
        if (!raw.contains("\"__PROMPT__\"")) {
            activityStatus.text = "Workflow needs a quoted \"__PROMPT__\" placeholder in the text encoder node."; return
        }
        generateButton.isEnabled = false
        activityStatus.text = "Submitting workflow to your local server..."
        io.execute {
            try {
                val wf = raw.replace("\"__PROMPT__\"", JSONObject.quote(p))
                val body = JSONObject().put("prompt", JSONObject(wf)).toString()
                val response = JSONObject(request("$base/prompt", "POST", body))
                val id = response.optString("prompt_id")
                if (id.isBlank()) throw IllegalStateException("Server did not return prompt_id: $response")
                runOnUiThread { activityStatus.text = "Job queued: $id\nWaiting for generation..." }
                var completed = false
                for (attempt in 0 until 180) {
                    Thread.sleep(2000)
                    val history = JSONObject(request("$base/history/$id", "GET"))
                    val item = history.optJSONObject(id)
                    if (item != null) {
                        val status = item.optJSONObject("status")
                        if (status?.optBoolean("completed", false) == true || item.has("outputs")) {
                            val outputs = item.optJSONObject("outputs")
                            val firstOutput = findFirstOutput(outputs)
                            runOnUiThread {
                                activityStatus.text = if (firstOutput != null) {
                                    "GENERATION FINISHED\nJob: $id\nOutput: ${firstOutput.first}\n\nTap here to open the generated file from your ComfyUI server."
                                } else {
                                    "GENERATION FINISHED\nJob: $id\nNo downloadable image/video output was found in the history response.\n\n${outputs?.toString(2) ?: item.toString(2)}"
                                }
                                activityStatus.setOnClickListener {
                                    firstOutput?.let { file ->
                                        val viewUri = Uri.parse(base).buildUpon().appendPath("view")
                                            .appendQueryParameter("filename", file.first)
                                            .appendQueryParameter("subfolder", file.second)
                                            .appendQueryParameter("type", file.third).build()
                                        try { startActivity(Intent(Intent.ACTION_VIEW, viewUri)) }
                                        catch (_: Exception) { activityStatus.text = "Cannot open output URL: $viewUri" }
                                    }
                                }
                            }
                            completed = true
                            break
                        }
                    }
                    runOnUiThread { activityStatus.text = "Generation running...\nJob: $id\nElapsed: ${(attempt + 1) * 2}s" }
                }
                if (!completed) runOnUiThread { activityStatus.text = "Still running or timed out waiting. Job ID: $id. Check the ComfyUI queue/history on your server." }
            } catch (e: Exception) {
                runOnUiThread { activityStatus.text = "Generation error: ${e.message}" }
            } finally {
                runOnUiThread { generateButton.isEnabled = true }
            }
        }
    }

    private fun findFirstOutput(outputs: JSONObject?): Triple<String, String, String>? {
        if (outputs == null) return null
        val keys = outputs.keys()
        while (keys.hasNext()) {
            val node = outputs.optJSONObject(keys.next()) ?: continue
            for (kind in listOf("images", "videos", "gifs", "audio")) {
                val files = node.optJSONArray(kind) ?: continue
                if (files.length() == 0) continue
                val file = files.optJSONObject(0) ?: continue
                val name = file.optString("filename")
                if (name.isNotBlank()) {
                    return Triple(name, file.optString("subfolder", ""), file.optString("type", "output"))
                }
            }
        }
        return null
    }

    private fun request(url: String, method: String, body: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 8000
        c.readTimeout = 15000
        c.setRequestProperty("Accept", "application/json")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        c.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code: $text")
        return text
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            data?.data?.let { uri: Uri ->
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { workflow.setText(it.readText()) }
            }
        }
    }

    private fun section(s: String) { content.addView(label(s, 11f, CYAN, true).apply { setPadding(0, dp(18), 0, dp(9)) }) }
    private fun edit(value: String, multi: Boolean) = EditText(this).apply {
        setText(value); setTextColor(TEXT); setHintTextColor(MUTED); textSize = 13f
        setPadding(dp(13), dp(12), dp(13), dp(12))
        background = rounded(PANEL, 12)
        if (multi) gravity = Gravity.TOP
        inputType = if (multi) android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
    }
    private fun actionButton(s: String) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(BG); background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(CYAN, 0xFF7CA8FF.toInt())).apply { cornerRadius = dp(15).toFloat() }
    }
    private fun secondaryButton(s: String) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 11f; setTextColor(CYAN); background = rounded(PANEL, 12)
    }
    private fun label(s: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun card(color: Int) = column().apply { background = rounded(color, 18) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun matchTop(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
