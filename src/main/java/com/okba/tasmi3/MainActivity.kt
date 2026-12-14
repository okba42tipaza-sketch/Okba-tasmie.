
package com.okba.tasmi3

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import java.util.Locale

class MainActivity : Activity() {

    private var recognizer: SpeechRecognizer? = null
    private lateinit var result: TextView
    private var listening = false
    private var finalText = ""
    private val handler = Handler(Looper.getMainLooper())

    private val permissionCode = 100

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
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED
                ) {
                    startListening()
                } else {
                    requestPermissions(
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        permissionCode
                    )
                }
            }
        }
        layout.addView(start)

        val stop = Button(this).apply {
            text = "إيقاف التسميع"
            setOnClickListener { stopListening() }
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

        listening = true
        finalText = ""
        result.text = "جارٍ تشغيل التسميع..."

        startRecognition()
    }

    private fun startRecognition() {
        if (!listening) return

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                result.text = if (finalText.isEmpty()) {
                    "استمع الآن..."
                } else {
                    finalText
                }
            }

            override fun onResults(bundle: Bundle?) {
                if (!listening) return

                val words = bundle?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val spoken = words?.firstOrNull().orEmpty()

                if (spoken.isNotBlank()) {
                    finalText = if (finalText.isEmpty()) {
                        spoken
                    } else {
                        "$finalText $spoken"
                    }
                }

                result.text = finalText.ifEmpty {
                    "لم يتم التعرف على الكلام"
                }

                handler.postDelayed({
                    if (listening) startRecognition()
                }, 400)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!listening) return

                val words = partialResults?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val partial = words?.firstOrNull()

                if (!partial.isNullOrBlank()) {
                    result.text = if (finalText.isEmpty()) {
                        partial
                    } else {
                        "$finalText $partial"
                    }
                }
            }

            override fun onError(error: Int) {
                if (!listening) return

                result.text = if (finalText.isEmpty()) {
                    "تعذر التعرف على الصوت، نحاول مجدداً..."
                } else {
                    finalText
                }

                handler.postDelayed({
                    if (listening) startRecognition()
                }, 700)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        recognizer?.startListening(intent)
    }

    private fun stopListening() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
        result.text = finalText.ifEmpty {
            "تم إيقاف التسميع"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == permissionCode) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                startListening()
            } else {
                result.text = "يجب السماح باستعمال الميكروفون"
            }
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
