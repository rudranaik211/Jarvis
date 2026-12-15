package com.jarvis.ai

import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import java.net.HttpURLConnection
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) {
            tts?.language = Locale("hi", "IN")
        }

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 100, 40, 40)

        val title = TextView(this)
        title.text ="J.A.R.V.I.S AI TEST 2"
        title.textSize = 32f

        status = TextView(this)
        status.text = "Jarvis AI is ready..."
        status.textSize = 20f

        val button = Button(this)
        button.text = "🎙️ TALK TO JARVIS"

        button.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "hi-IN"
            )
            intent.putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Boliye, main sun raha hoon"
            )

            try {
                startActivityForResult(intent, 100)
            } catch (e: Exception) {
                status.text = "Voice recognition unavailable"
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(button)

        setContentView(layout)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            val result = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val spokenText = result?.firstOrNull() ?: return
            askGemini(spokenText)
        }
    }

    private fun askGemini(question: String) {
        status.text = "JARVIS is thinking..."

        Thread {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY

                if (apiKey.isBlank()) {
                    throw Exception("API key missing. Check GitHub Secret.")
                }

                val url = URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"
                )

                val connection = url.openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 30000
                connection.readTimeout = 30000
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )
                connection.setRequestProperty(
                    "x-goog-api-key",
                    apiKey
                )

                val prompt = """
                    You are JARVIS, a friendly intelligent voice assistant.
                    Reply naturally in simple Hindi or Hinglish.
                    Keep answers clear and conversational.
                    User says: $question
                """.trimIndent()

                val body = JSONObject()
                val contents = JSONArray()
                val content = JSONObject()
                val parts = JSONArray()
                val part = JSONObject()

                part.put("text", prompt)
                parts.put(part)
                content.put("parts", parts)
                contents.put(content)
                body.put("contents", contents)

                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode

                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader().use {
                        it.readText()
                    }
                } else {
                    connection.errorStream?.bufferedReader()?.use {
                        it.readText()
                    } ?: "HTTP error $responseCode"
                }

                if (responseCode !in 200..299) {
                    throw Exception("Gemini API error: $responseCode")
                }

                val json = JSONObject(responseText)
                val candidates = json.getJSONArray("candidates")
                val responseParts = candidates
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")

                val answer = StringBuilder()

                for (i in 0 until responseParts.length()) {
                    val item = responseParts.getJSONObject(i)
                    if (item.has("text")) {
                        answer.append(item.getString("text"))
                    }
                }

                val reply = answer.toString().trim()

                if (reply.isBlank()) {
                    throw Exception("No AI response received")
                }

                runOnUiThread {
                    status.text = "JARVIS: $reply"
                    tts?.speak(
                        reply,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "jarvis_reply"
                    )
                }

                connection.disconnect()

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Error: ${e.message}"
                }
            }
        }.start()
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
