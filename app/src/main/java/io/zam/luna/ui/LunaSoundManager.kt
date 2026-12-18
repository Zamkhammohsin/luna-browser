package io.zam.luna.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object LunaSoundManager {
    private var soundPool: SoundPool? = null
    private var tapId: Int = 0
    private var tabId: Int = 0
    private var toggleId: Int = 0
    private var initialized = false

    @Volatile
    var enabled: Boolean = false
        private set

    @Volatile
    var volume: Float = 0.65f
        private set

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()

            val dir = File(context.cacheDir, "luna_sounds").apply { mkdirs() }
            val tapFile = File(dir, "sound_tap.wav")
            val tabFile = File(dir, "sound_tab.wav")
            val toggleFile = File(dir, "sound_toggle.wav")

            if (!tapFile.exists()) writeSoftToneWav(tapFile, freqHz = 980.0, durationMs = 16, decay = 22.0, amp = 0.28)
            if (!tabFile.exists()) writeSoftToneWav(tabFile, freqHz = 420.0, durationMs = 34, decay = 14.0, amp = 0.34)
            if (!toggleFile.exists()) writeSoftToneWav(toggleFile, freqHz = 680.0, durationMs = 22, decay = 18.0, amp = 0.30)

            tapId = pool.load(tapFile.absolutePath, 1)
            tabId = pool.load(tabFile.absolutePath, 1)
            toggleId = pool.load(toggleFile.absolutePath, 1)
            soundPool = pool
            initialized = true
        }
    }

    fun configure(enabled: Boolean, volume: Float) {
        this.enabled = enabled
        this.volume = volume.coerceIn(0f, 1f)
    }

    fun playTap() = play(tapId, 0.9f)
    fun playTab() = play(tabId, 1.0f)
    fun playToggle() = play(toggleId, 0.95f)

    private fun play(soundId: Int, gain: Float) {
        if (!enabled || soundId == 0) return
        val vol = (volume * gain).coerceIn(0f, 1f)
        if (vol <= 0.005f) return
        soundPool?.play(soundId, vol, vol, 1, 0, 1.0f)
    }

    private fun writeSoftToneWav(
        outFile: File,
        freqHz: Double,
        durationMs: Int,
        decay: Double,
        amp: Double
    ) {
        val sampleRate = 22050
        val numSamples = (sampleRate * durationMs) / 1000
        val pcm = ByteArray(numSamples * 2)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t * 10.0) * (1.0 - (i.toDouble() / numSamples))
            val sample = (sin(2.0 * PI * freqHz * t) * env * amp * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }

        val dataSize = pcm.size
        val totalDataLen = dataSize + 36
        val byteRate = sampleRate * 2
        FileOutputStream(outFile).use { fos ->
            val header = byteArrayOf(
                'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
                (totalDataLen and 0xff).toByte(), ((totalDataLen shr 8) and 0xff).toByte(),
                ((totalDataLen shr 16) and 0xff).toByte(), ((totalDataLen shr 24) and 0xff).toByte(),
                'W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(),
                'f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte(),
                16, 0, 0, 0,
                1, 0,
                1, 0,
                (sampleRate and 0xff).toByte(), ((sampleRate shr 8) and 0xff).toByte(),
                ((sampleRate shr 16) and 0xff).toByte(), ((sampleRate shr 24) and 0xff).toByte(),
                (byteRate and 0xff).toByte(), ((byteRate shr 8) and 0xff).toByte(),
                ((byteRate shr 16) and 0xff).toByte(), ((byteRate shr 24) and 0xff).toByte(),
                2, 0,
                16, 0,
                'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte(),
                (dataSize and 0xff).toByte(), ((dataSize shr 8) and 0xff).toByte(),
                ((dataSize shr 16) and 0xff).toByte(), ((dataSize shr 24) and 0xff).toByte()
            )
            fos.write(header)
            fos.write(pcm)
        }
    }
}
