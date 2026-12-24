package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural cartoon sound synthesizer.
 * Generates harmless, bouncy PCM effects (bonks, boings, wood clacks, pop-outs, fanfare)
 * with zero external audio asset dependencies.
 */
class CartoonSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var lastFootstepMs: Long = 0L

    @Volatile
    private var lastYelpMs: Long = 0L

    @Volatile
    private var stepToggle: Boolean = false

    fun playPickup(quirk: LetterQuirkType) {
        if (isMuted) return
        // Goofy cork-pop / bubble bloop upward
        val startHz = quirk.audioBaseHz * 1.05f
        scope.launch {
            val pop = synthesizeSweep(startHz * 0.75f, startHz * 2.25f, 85, 0.28f, WaveType.SINE)
            val bloop = synthesizeSweep(startHz * 1.8f, startHz * 2.6f, 55, 0.16f, WaveType.TRIANGLE)
            val out = ShortArray(pop.size + bloop.size)
            pop.copyInto(out, 0)
            bloop.copyInto(out, pop.size)
            playBuffer(out)
        }
    }

    fun playSwing(quirk: LetterQuirkType) {
        if (isMuted) return
        // Comic whip-whoosh whistle tailored to letter weight
        val peak = quirk.audioBaseHz * 1.85f
        val end = quirk.audioBaseHz * 0.42f
        val ms = when (quirk) {
            LetterQuirkType.HEAVY_CHONK -> 170
            LetterQuirkType.ZIPPY_STICK -> 95
            else -> 130
        }
        playSweep(peak, end, durationMs = ms, volume = 0.20f, wave = WaveType.TRIANGLE)
    }

    fun playFootstep(isScared: Boolean, speedFactor: Float) {
        if (isMuted) return
        val now = System.currentTimeMillis()
        val minInterval = if (isScared) 115L else 175L
        if (now - lastFootstepMs < minInterval) return
        lastFootstepMs = now
        stepToggle = !stepToggle

        val vol = (0.09f + speedFactor * 0.09f).coerceIn(0.08f, 0.18f)
        if (isScared) {
            // Frantic cartoon xylophone tip-toe scamper!
            val base = if (stepToggle) 740f else 890f
            playSweep(base, base * 1.38f, durationMs = 46, volume = vol, wave = WaveType.SINE)
        } else {
            // Playful bouncy rubber-bongo pattering
            val base = if (stepToggle) 230f else 285f
            playSweep(base, base * 1.5f, durationMs = 52, volume = vol, wave = WaveType.TRIANGLE)
        }
    }

    fun playScaredYelp() {
        if (isMuted) return
        val now = System.currentTimeMillis()
        if (now - lastYelpMs < 1300L) return
        lastYelpMs = now
        scope.launch {
            // Startled cartoon "eek-gulp!"
            val squeak = synthesizeSweep(560f, 1180f, 80, 0.22f, WaveType.SINE)
            val wobble = synthesizeSweep(980f, 680f, 70, 0.16f, WaveType.TRIANGLE)
            val out = ShortArray(squeak.size + wobble.size)
            squeak.copyInto(out, 0)
            wobble.copyInto(out, squeak.size)
            playBuffer(out)
        }
    }

    fun playBonk(quirk: LetterQuirkType, comboLevel: Int = 1) {
        if (isMuted) return
        val comboPitch = (1f + (comboLevel.coerceIn(1, 6) - 1) * 0.09f)
        when (quirk) {
            LetterQuirkType.HEAVY_CHONK -> {
                // Deep rubbery klonk + goofy dizzy cuckoo ping!
                playSweep(195f * comboPitch, 62f, durationMs = 210, volume = 0.44f, wave = WaveType.SQUARE_SOFT)
                playSweep(560f * comboPitch, 320f, durationMs = 115, volume = 0.22f, wave = WaveType.SINE)
            }
            LetterQuirkType.SUPER_BOUNCER -> {
                // Classic cartoon boing spring wobble!
                playBoing(baseHz = 235f * comboPitch, durationMs = 310, volume = 0.38f)
            }
            LetterQuirkType.ZIPPY_STICK -> {
                // Crisp comedic xylophone bop-tink!
                playSweep(720f * comboPitch, 410f, durationMs = 100, volume = 0.30f, wave = WaveType.SINE)
                playSweep(1040f * comboPitch, 1320f, durationMs = 60, volume = 0.15f, wave = WaveType.SINE)
            }
            LetterQuirkType.WILD_SPINNER -> {
                // Whack + ascending slide twinkle
                playSweep(390f * comboPitch, 145f, durationMs = 150, volume = 0.35f, wave = WaveType.TRIANGLE)
                playSweep(760f * comboPitch, 1140f, durationMs = 105, volume = 0.19f, wave = WaveType.SINE)
            }
        }
    }

    fun playWallBounce() {
        if (isMuted) return
        playBoing(baseHz = 180f, durationMs = 160, volume = 0.20f)
    }

    fun playEliminated() {
        if (isMuted) return
        scope.launch {
            // Classic goofy slide-whistle drop!
            val whistle = synthesizeSweep(880f, 150f, 340, 0.32f, WaveType.SINE)
            val puff = synthesizeSweep(220f, 95f, 110, 0.22f, WaveType.SQUARE_SOFT)
            val out = ShortArray(whistle.size + puff.size)
            whistle.copyInto(out, 0)
            puff.copyInto(out, whistle.size)
            playBuffer(out)
        }
    }

    fun playKillGrow() {
        if (isMuted) return
        scope.launch {
            // Funny balloon-puff inflation up-sweep when growing bigger & rounder!
            val puff = synthesizeSweep(220f, 590f, 150, 0.28f, WaveType.SINE)
            val chime = synthesizeSweep(620f, 880f, 110, 0.22f, WaveType.TRIANGLE)
            val out = ShortArray(puff.size + chime.size)
            puff.copyInto(out, 0)
            chime.copyInto(out, puff.size)
            playBuffer(out)
        }
    }

    fun playRevive() {
        if (isMuted) return
        scope.launch {
            // Upbeat cartoon pop-back-in boing chime
            val pop = synthesizeSweep(320f, 760f, 95, 0.24f, WaveType.SINE)
            val sparkle = synthesizeSweep(760f, 1046f, 120, 0.22f, WaveType.TRIANGLE)
            val out = ShortArray(pop.size + sparkle.size)
            pop.copyInto(out, 0)
            sparkle.copyInto(out, pop.size)
            playBuffer(out)
        }
    }

    fun playGrab() {
        if (isMuted) return
        playSweep(240f, 480f, durationMs = 75, volume = 0.22f, wave = WaveType.TRIANGLE)
    }

    fun playThrow() {
        if (isMuted) return
        scope.launch {
            val whoosh = synthesizeSweep(620f, 190f, 180, 0.28f, WaveType.TRIANGLE)
            val snap = synthesizeSweep(460f, 920f, 65, 0.16f, WaveType.SINE)
            val out = ShortArray(whoosh.size + snap.size)
            snap.copyInto(out, 0)
            whoosh.copyInto(out, snap.size)
            playBuffer(out)
        }
    }

    fun playPitFall() {
        if (isMuted) return
        scope.launch {
            // Classic cartoon echoing whistle tumbling into an abyss!
            val whistle = synthesizeSweep(1100f, 140f, 520, 0.34f, WaveType.SINE)
            playBuffer(whistle)
        }
    }

    fun playVictoryFanfare() {
        if (isMuted) return
        scope.launch {
            val notes = listOf(523.25f to 110, 659.25f to 110, 783.99f to 110, 1046.50f to 340)
            val totalSamples = notes.sumOf { (it.second * sampleRate) / 1000 }
            val out = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, ms) in notes) {
                val seg = synthesizeSweep(freq, freq * 1.02f, ms, 0.3f, WaveType.TRIANGLE)
                seg.copyInto(out, cursor)
                cursor += seg.size
            }
            playBuffer(out)
        }
    }

    fun playUiPop() {
        if (isMuted) return
        playSweep(420f, 640f, durationMs = 60, volume = 0.16f, wave = WaveType.SINE)
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE_SOFT }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, volume: Float, wave: WaveType) {
        scope.launch {
            val pcm = synthesizeSweep(startHz, endHz, durationMs, volume, wave)
            playBuffer(pcm)
        }
    }

    private fun playBoing(baseHz: Float, durationMs: Int, volume: Float) {
        scope.launch {
            val count = (durationMs * sampleRate) / 1000
            val out = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val progress = i.toFloat() / count
                val vibrato = sin(2.0 * PI * 18.0 * t).toFloat() * 65f * (1f - progress)
                val freq = baseHz + progress * 240f + vibrato
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-progress * 3.8f) * (1f - exp(-i / 60f))
                val sample = sin(phase).toFloat() * env * volume
                out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            playBuffer(out)
        }
    }

    private fun synthesizeSweep(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        volume: Float,
        wave: WaveType
    ): ShortArray {
        val count = (durationMs * sampleRate) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toFloat() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / sampleRate
            val raw = when (wave) {
                WaveType.SINE -> sin(phase).toFloat()
                WaveType.TRIANGLE -> {
                    val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
                    (if (norm < 0.5) 4.0 * norm - 1.0 else 3.0 - 4.0 * norm).toFloat()
                }
                WaveType.SQUARE_SOFT -> {
                    val s = sin(phase).toFloat()
                    (s * 0.7f + sin(phase * 3.0).toFloat() * 0.25f)
                }
            }
            val attack = (1f - exp(-i / 55f))
            val decay = exp(-progress * 4.5f)
            val sample = raw * attack * decay * volume
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playBuffer(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        runCatching {
            val bufferSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        }
    }
}
