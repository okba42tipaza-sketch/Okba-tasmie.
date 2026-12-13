
package com.okba.tasmi3

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import java.util.Locale

class MainActivity : Activity() {

    private var recognizer: SpeechRecognizer? = null
    private lateinit var result: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 30, 24, 30)
            setBackgroundColor(Color.rgb(248, 246, 238))
        }

        fun addText(text: String, size: Float) {
            layout.addView(TextView(this).apply {
                this.text = text
                textSize = size
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(35, 75, 55))
                setPadding(8, 12, 8, 12)
            })
        }

        addText("عقبة للتسميع", 28f)
        addText("اختر موضع التسميع وابدأ القراءة", 18f)

        val surahs = arrayOf(
            "الفاتحة", "البقرة", "آل عمران", "النساء",
            "المائدة", "الأنعام", "الأعراف", "الأنفال",
            "التوبة", "يونس", "هود", "يوسف"
        )

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            surahs
        )
        layout.addView(spinner)

        val ayah = EditText(this).apply {
            hint = "رقم آية البداية"
            inputType = 2
            gravity = Gravity.CENTER
        }
        layout.addView(ayah)

        result = TextView(this).apply {
            text = "سيظهر هنا ما تتلوه"
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(8, 25, 8, 25)
        }
        layout.addView(result)

        val start = Button(this).apply {
            text = "ابدأ التسميع"
            setOnClickListener { startListening() }
        }
        layout.addView(start)

        val stop = Button(this).apply {
            text = "إيقاف التسميع"
            setOnClickListener {
                recognizer?.stopListening()
            }
        }
        layout.addView(stop)

        addText("نسخة أولية: التعرف على الصوت قيد التطوير", 14f)

        setContentView(layout)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            result.text = "التعرف على الصوت غير متاح في هذا الجهاز"
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(bundle: Bundle?) {
                val words = bundle?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )
                result.text = words?.firstOrNull() ?: "لم يتم التعرف على الكلام"
            }

            override fun onError(error: Int) {
                result.text = "تعذر التعرف على الصوت. حاول مجدداً."
            }

            override fun onReadyForSpeech(params: Bundle?) {
                result.text = "استمع الآن..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        recognizer?.startListening(intent)
    }

    override fun onDestroy() {
        recognizer?.destroy()
        super.onDestroy()
    }
}
