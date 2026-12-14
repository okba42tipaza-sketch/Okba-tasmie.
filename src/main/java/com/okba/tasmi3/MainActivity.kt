
package com.okba.tasmi3

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.widget.*
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {

    private var recognizer: SpeechRecognizer? = null
    private lateinit var result: TextView
    private var listening = false
    private var finalText = ""

    private val handler = Handler(Looper.getMainLooper())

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

        layout.addView(Button(this).apply {
            text = "ابدأ التسميع"
            setOnClickListener { startListening() }
        })

        layout.addView(Button(this).apply {
            text = "إيقاف التسميع"
            setOnClickListener { stopListening() }
        })

        addText("الاستماع المتواصل - نسخة تجريبية", 14f)

        setContentView(layout)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            result.text = "خدمة التعرف على الصوت غير متاحة"
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 100
            )
            return
        }

        finalText = ""
        listening = true
        result.text = "استعد للقراءة..."

        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            setupListener()
        }

        listenAgain()
    }

    private fun setupListener() {
        recognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                result.text = if (finalText.isEmpty())
                    "استمع الآن..."
                else finalText + "\n\nاستمع الآن..."
            }

            override fun onResults(bundle: Bundle?) {
                if (!listening) return

                val words = bundle?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val recognized = words?.firstOrNull()

                if (!recognized.isNullOrBlank()) {
                    finalText = (finalText + " " + recognized).trim()
                }

                result.text = finalText.ifEmpty { "لم يتم التعرف على الكلام" }

                listenAgain()
            }

            override fun onPartialResults(bundle: Bundle?) {
                if (!listening) return

                val words = bundle?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val partial = words?.firstOrNull()

                if (!partial.isNullOrBlank()) {
                    result.text = (finalText + " " + partial).trim()
                }
            }

            override fun onError(error: Int) {
                if (!listening) return

                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    listening = false
                    result.text = "يرجى السماح باستعمال الميكروفون"
                    return
                }

                handler.postDelayed({
                    if (listening) listenAgain()
                }, 700)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun listenAgain() {
        if (!listening) return

        handler.removeCallbacksAndMessages(null)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            handler.postDelayed({
                if (listening) listenAgain()
            }, 1000)
        }
    }

    private fun stopListening() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
        result.text = finalText.ifEmpty { "تم إيقاف التسميع" }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else if (requestCode == 100) {
            result.text = "يجب السماح باستعمال الميكروفون"
        }
    }

    override fun onDestroy() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        super.onDestroy()
    }
}
