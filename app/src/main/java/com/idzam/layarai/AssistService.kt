package com.idzam.layarai

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class AssistService : AccessibilityService() {
    companion object {
        @Volatile
        var instance: AssistService? = null
    }

    val main = Handler(Looper.getMainLooper())
    lateinit var ui: OverlayUi
    lateinit var agent: Agent
    lateinit var engine: Engine

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: String? = null

    /** Animasi bicara mengikuti suara yang benar-benar terdengar: mulai saat suara mulai, berhenti saat selesai. */
    private val ttsListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            if (::ui.isInitialized) ui.speechStart()
        }

        override fun onDone(utteranceId: String?) {
            if (::ui.isInitialized) ui.speechEnd()
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            if (::ui.isInitialized) ui.speechEnd()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (::ui.isInitialized) ui.remove()
        if (::engine.isInitialized) engine.shutdown()
        Persona.load(this)
        Ai.appCtx = applicationContext
        Ai.onFallback = { msg -> if (::ui.isInitialized) ui.addNote(msg) }
        engine = Engine(this)
        agent = Agent(this)
        ui = OverlayUi(this)
        ui.show()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    /** Layar diputar (tegak/miring): rapikan posisi panel setelah ukuran layar baru berlaku. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::ui.isInitialized) main.postDelayed({ ui.onRotate() }, 450)
    }

    override fun onInterrupt() {}

    /** Jalankan blok di main thread dan tunggu hasilnya. */
    fun <T> onMain(block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        val task = FutureTask(Callable { block() })
        main.post(task)
        return task.get(8, TimeUnit.SECONDS)
    }

    // ---------- suara ----------

    /** Perintah suara (mikrofon). */
    val voice = VoiceInput(this)

    /** True kalau pesan terakhir datang lewat suara: Vulpi menjawab dengan suara walau Suara jawaban mati. */
    @Volatile
    var voiceTurn: Boolean = false

    @Volatile
    private var voiceSeq = 0
    private var neuralNoted = false

    fun willSpeak(): Boolean = Prefs.tts(this) || voiceTurn

    /** Ucapkan teks: Piper (di HP) kalau tersedia, kalau tidak suara bawaan HP. */
    fun speak(text: String) {
        if (NeuralVoice.isAvailable() && Prefs.neuralVoice(this)) {
            val seq = ++voiceSeq
            Thread {
                if (!NeuralVoice.ready()) {
                    if (::ui.isInitialized && !NeuralVoice.loadingNow()) {
                        ui.addNote("Menyiapkan suara Vulpi (sekali saja, beberapa detik)...")
                    }
                    NeuralVoice.prepare(this)
                }
                if (seq != voiceSeq) return@Thread
                if (NeuralVoice.ready()) {
                    main.post { tts?.stop() }
                    NeuralVoice.speak(text, object : NeuralVoice.Listener {
                        override fun onStart() {
                            if (seq == voiceSeq && ::ui.isInitialized) ui.speechStart()
                        }

                        override fun onLevel(v: Float) {
                            if (seq == voiceSeq && ::ui.isInitialized) ui.speechLevel(v)
                        }

                        override fun onDone() {
                            if (seq == voiceSeq && ::ui.isInitialized) ui.speechEnd()
                        }
                    })
                } else {
                    if (!neuralNoted) {
                        neuralNoted = true
                        if (::ui.isInitialized) ui.addNote("Suara Piper belum bisa dipakai (" + NeuralVoice.lastError + "). Memakai suara bawaan HP.")
                    }
                    speakSystem(text)
                }
            }.start()
            return
        }
        speakSystem(text)
    }

    /** Tekan mikrofon: dengarkan satu kali. Tekan lagi untuk membatalkan. */
    fun toggleVoiceInput() {
        main.post {
            if (voice.listening) {
                voice.stop()
                ui.listenEnd()
                return@post
            }
            if (!voice.hasPermission()) {
                ui.addNote("Aku perlu izin mikrofon dulu. Aku buka halaman izinnya.")
                try {
                    val i = Intent(this, MainActivity::class.java)
                    i.putExtra("ask_mic", true)
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(i)
                } catch (_: Throwable) {
                    ui.addNote("Kalau halamannya tidak terbuka, buka aplikasi Vulpi, lalu Pengaturan > Mikrofon.")
                }
                return@post
            }
            stopSpeaking()
            ui.listenStart()
            voice.start(
                onLevel = { ui.listenLevel(it) },
                onPartial = { ui.listenPartial(it) },
                onFinal = {
                    ui.listenEnd()
                    voiceTurn = true
                    ui.submitVoice(it)
                },
                onFail = { why ->
                    ui.listenEnd()
                    ui.addNote(
                        when (why) {
                            "perm" -> "Izin mikrofon belum diberikan. Buka Pengaturan > Mikrofon di aplikasi Vulpi."
                            "none" -> "HP ini tidak punya layanan pengenal suara."
                            "kosong" -> "Aku nggak dengar apa-apa. Coba lagi ya."
                            else -> "Pengenal suara gagal ($why)."
                        }
                    )
                }
            )
        }
    }

    private fun speakSystem(text: String) {
        main.post {
            if (tts == null) {
                pendingSpeech = text
                tts = TextToSpeech(this) { st ->
                    if (st == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        tts?.setOnUtteranceProgressListener(ttsListener)
                        tts?.language = Locale("id", "ID")
                        pendingSpeech?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "p") }
                        pendingSpeech = null
                    }
                }
            } else if (ttsReady) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "p")
            }
        }
    }

    fun stopSpeaking() {
        voiceSeq++
        NeuralVoice.stop()
        main.post {
            tts?.stop()
            if (::ui.isInitialized) ui.speechEnd()
        }
    }

    /** Tombol close: matikan layanan sepenuhnya. */
    fun exit() {
        Toast.makeText(this, "Vulpi dimatikan. Aktifkan lagi lewat Aksesibilitas.", Toast.LENGTH_LONG).show()
        ui.remove()
        disableSelf()
    }

    override fun onDestroy() {
        if (::ui.isInitialized) ui.remove()
        if (::engine.isInitialized) engine.shutdown()
        voice.stop()
        NeuralVoice.stop()
        tts?.shutdown()
        tts = null
        instance = null
        super.onDestroy()
    }
}
