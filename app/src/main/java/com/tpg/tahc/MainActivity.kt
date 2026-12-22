package com.tpg.tahc

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.view.Gravity
import android.widget.*
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class MainActivity : Activity() {
    private val client = OkHttpClient()
    private lateinit var transcript: TextView
    private lateinit var prompt: EditText
    private lateinit var apiKey: EditText
    private lateinit var model: EditText
    private lateinit var sendButton: Button
    private val history = JSONArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(12, 12, 12))
        }
        val title = TextView(this).apply {
            text = "TPGtahC  •  ULTIMATE"
            textSize = 21f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(0, 8, 0, 12)
        }
        apiKey = EditText(this).apply {
            hint = "OpenAI API key (yalnızca bu oturumda)"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE); inputType = 129
        }
        model = EditText(this).apply {
            setText("gpt-4.1-mini"); hint = "Model adı"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
        }
        val query = EditText(this).apply {
            hint = "Web'de aranacak konu"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
        }
        val web = Button(this).apply {
            text = "Google'da ara"
            setOnClickListener {
                val q = query.text.toString().trim()
                if (q.isNotEmpty()) startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
            }
        }
        val accessibility = Button(this).apply {
            text = "Ekran kontrol iznini yönet"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(Button(this).apply {
            text = "Geri"
            setOnClickListener {
                val svc = ControlAccessibilityService.active
                if (svc == null) toast("Önce Android ayarlarından TPGtahC servisini aç.")
                else svc.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(Button(this).apply {
            text = "Yukarı kaydır"
            setOnClickListener {
                val svc = ControlAccessibilityService.active
                if (svc == null) toast("Önce erişilebilirlik iznini aç.")
                else if (!svc.swipeUp()) toast("Kaydırma gönderilemedi.")
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val coords = EditText(this).apply {
            hint = "Dokunma koordinatı: x,y"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
        }
        val tap = Button(this).apply {
            text = "Koordinata dokun"
            setOnClickListener {
                val p = coords.text.toString().split(",")
                val svc = ControlAccessibilityService.active
                if (svc == null) toast("Önce erişilebilirlik iznini aç.")
                else if (p.size != 2) toast("Koordinatı x,y biçiminde yaz.")
                else try {
                    if (!svc.tap(p[0].trim().toFloat(), p[1].trim().toFloat())) toast("Dokunma gönderilemedi.")
                } catch (_: Exception) { toast("Koordinat geçersiz.") }
            }
        }
        transcript = TextView(this).apply {
            text = "Hazır. API anahtarını girerek sohbet başlat.\nWeb araması tarayıcıda açılır. Ekran kontrolü yalnızca sen etkinleştirince ve düğmeye basınca çalışır.\nBu sürüm ekran görüntüsünü modele göndermez."
            textSize = 15f; setTextColor(Color.LTGRAY); setPadding(8, 10, 8, 10)
        }
        val scroll = ScrollView(this).apply { addView(transcript) }
        prompt = EditText(this).apply {
            hint = "Mesajını yaz…"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
        }
        sendButton = Button(this).apply { text = "Gönder"; setOnClickListener { sendToAI() } }

        root.addView(title); root.addView(apiKey); root.addView(model)
        root.addView(query); root.addView(web); root.addView(accessibility)
        root.addView(controls); root.addView(coords); root.addView(tap)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(prompt); root.addView(sendButton)
        setContentView(root)
    }

    private fun sendToAI() {
        val key = apiKey.text.toString().trim()
        val message = prompt.text.toString().trim()
        if (key.isEmpty()) { toast("API anahtarını gir."); return }
        if (message.isEmpty()) return
        val selectedModel = model.text.toString().trim().ifBlank { "gpt-4.1-mini" }
        append("Sen", message); prompt.setText(""); sendButton.isEnabled = false
        history.put(JSONObject().put("role", "user").put("content", message))
        val body = JSONObject().put("model", selectedModel).put("input", history)
        val request = Request.Builder().url("https://api.openai.com/v1/responses")
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread { append("Hata", e.message ?: "Bağlantı başarısız"); sendButton.isEnabled = true }
            }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    val answer = try {
                        val obj = JSONObject(raw)
                        val output = obj.optJSONArray("output") ?: JSONArray()
                        var result = ""
                        for (i in 0 until output.length()) {
                            val parts = output.optJSONObject(i)?.optJSONArray("content") ?: continue
                            for (j in 0 until parts.length()) {
                                val part = parts.optJSONObject(j) ?: continue
                                if (part.optString("type") == "output_text") result += part.optString("text")
                            }
                        }
                        if (result.isBlank()) "API yanıtı alınamadı: $raw" else result
                    } catch (_: Exception) { "Yanıt okunamadı: $raw" }
                    runOnUiThread {
                        append("TPGtahC", answer)
                        history.put(JSONObject().put("role", "assistant").put("content", answer))
                        sendButton.isEnabled = true
                    }
                }
            }
        })
    }

    private fun append(who: String, message: String) { transcript.append("\n\n$who:\n$message") }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
