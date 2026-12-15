
package com.jarvis.ai

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) {
            tts?.language = Locale("en", "IN")
        }

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 100, 40, 40)

        val title = TextView(this)
        title.text = "J.A.R.V.I.S"
        title.textSize = 32f

        val button = Button(this)
        button.text = "ACTIVATE JARVIS"
        button.setOnClickListener {
            tts?.speak(
                "Hello Rudra. Jarvis is online.",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "jarvis"
            )
        }

        layout.addView(title)
        layout.addView(button)
        setContentView(layout)
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
