package com.skyglass.app.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceBriefingHelper(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context, this)
    private var ready = false

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
    }

    fun speak(text: String, isHindi: Boolean) {
        if (!ready) return
        tts.language = if (isHindi) Locale("hi", "IN") else Locale.US
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sky_glass_briefing")
    }

    fun shutdown() = tts.shutdown()
}
