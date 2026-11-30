package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.WeaponCategory
import com.example.model.WeaponType
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

class TacticalAudioEngine {

    private class ActiveVoice(
        val pcm: ShortArray,
        var pos: Int = 0,
        val gain: Float = 1f
    )

    private val sampleRate = 44100
    private val voiceLock = Any()
    private val activeVoices = ArrayList<ActiveVoice>(16)

    @Volatile
    private var masterVolume = 0.90f

    @Volatile
    private var sfxVolume = 0.95f

    @Volatile
    private var hitmarkerEnabled = true

    @Volatile
    private var running = false
    private var mixerThread: Thread? = null

    private val sniperPcm: ShortArray
    private val shotgunPcm: ShortArray
    private val arPcm: ShortArray
    private val lmgPcm: ShortArray
    private val marksmanPcm: ShortArray
    private val distantSniperPcm: ShortArray
    private val distantShotgunPcm: ShortArray
    private val distantArPcm: ShortArray
    private val sniperReloadPcm: ShortArray
    private val shotgunReloadPcm: ShortArray
    private val arReloadPcm: ShortArray
    private val lmgReloadPcm: ShortArray
    private val hitmarkerPcm: ShortArray
    private val headshotPcm: ShortArray
    private val slidePcm: ShortArray
    private val jumpPcm: ShortArray
    private val footstepPcm: ShortArray
    private val killConfirmPcm: ShortArray
    private val adsInPcm: ShortArray
    private val adsOutPcm: ShortArray
    private val swapPcm: ShortArray
    private val sniperInspectPcm: ShortArray
    private val shotgunInspectPcm: ShortArray
    private val uiClickPcm: ShortArray
    private val karambitSlashPcm: ShortArray
    private val lightsaberSlashPcm: ShortArray
    private val karambitSwapPcm: ShortArray
    private val lightsaberIgnitePcm: ShortArray

    init {
        sniperPcm = synthesizeSniperShot()
        shotgunPcm = synthesizeShotgunBlast()
        arPcm = synthesizeArShot()
        lmgPcm = synthesizeLmgShot()
        marksmanPcm = synthesizeMarksmanShot()
        distantSniperPcm = synthesizeDistantShot(isSniper = true)
        distantShotgunPcm = synthesizeDistantShot(isSniper = false)
        distantArPcm = synthesizeDistantShot(isSniper = false)
        sniperReloadPcm = synthesizeSniperReload()
        shotgunReloadPcm = synthesizeShotgunReload()
        arReloadPcm = synthesizeArReload()
        lmgReloadPcm = synthesizeLmgReload()
        hitmarkerPcm = synthesizeHitmarker(isHeadshot = false)
        headshotPcm = synthesizeHitmarker(isHeadshot = true)
        slidePcm = synthesizeSlide()
        jumpPcm = synthesizeJump()
        footstepPcm = synthesizeFootstep()
        killConfirmPcm = synthesizeKillConfirm()
        adsInPcm = synthesizeAds(zoomingIn = true)
        adsOutPcm = synthesizeAds(zoomingIn = false)
        swapPcm = synthesizeSwap()
        sniperInspectPcm = synthesizeSniperInspect()
        shotgunInspectPcm = synthesizeShotgunInspect()
        uiClickPcm = synthesizeUiClick()
        karambitSlashPcm = synthesizeKarambitSlash()
        lightsaberSlashPcm = synthesizeLightsaberSlash()
        karambitSwapPcm = synthesizeKarambitSwap()
        lightsaberIgnitePcm = synthesizeLightsaberIgnite()
    }

    fun startMixer() {
        if (running) return
        running = true
        val t = Thread({
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }
            val chunkSamples = 512 // ~11.6 ms per slice at 44.1 kHz
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 4)

            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) {
                running = false
                return@Thread
            }

            runCatching { track.play() }
            val mixFloat = FloatArray(chunkSamples)
            val mixShort = ShortArray(chunkSamples)

            while (running) {
                mixFloat.fill(0f)
                var hasSound = false

                synchronized(voiceLock) {
                    var i = activeVoices.size - 1
                    while (i >= 0) {
                        val v = activeVoices[i]
                        val rem = v.pcm.size - v.pos
                        if (rem <= 0) {
                            activeVoices.removeAt(i)
                        } else {
                            hasSound = true
                            val count = min(chunkSamples, rem)
                            val g = v.gain
                            val src = v.pcm
                            val p = v.pos
                            for (s in 0 until count) {
                                mixFloat[s] += (src[p + s] / 32767f) * g
                            }
                            v.pos += count
                            if (v.pos >= v.pcm.size) {
                                activeVoices.removeAt(i)
                            }
                        }
                        i--
                    }
                }

                val writeOk = runCatching {
                    if (hasSound) {
                        val master = (masterVolume * sfxVolume).coerceIn(0f, 1.4f)
                        for (s in 0 until chunkSamples) {
                            val shaped = tanh((mixFloat[s] * master).toDouble()).toFloat()
                            mixShort[s] = (shaped * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                        }
                        track.write(mixShort, 0, chunkSamples) >= 0
                    } else {
                        mixShort.fill(0)
                        track.write(mixShort, 0, chunkSamples) >= 0
                    }
                }.getOrDefault(false)
                if (!writeOk && !running) break
            }

            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }, "CallOfFire-AudioMixer")
        t.isDaemon = true
        t.start()
        mixerThread = t
    }

    fun shutdown() {
        running = false
        mixerThread = null
        synchronized(voiceLock) { activeVoices.clear() }
    }

    fun updateVolumes(master: Float, sfx: Float, hitmarker: Boolean) {
        masterVolume = master.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        hitmarkerEnabled = hitmarker
    }

    fun playWeaponShot(category: WeaponCategory, weapon: WeaponType? = null) {
        when (category) {
            WeaponCategory.AR -> enqueueVoice(arPcm, 0.96f)
            WeaponCategory.SHOTGUN -> enqueueVoice(shotgunPcm, 1.20f)
            WeaponCategory.SNIPER -> enqueueVoice(sniperPcm, 1.22f)
            WeaponCategory.LMG -> enqueueVoice(lmgPcm, 0.94f)
            WeaponCategory.MARKSMAN -> enqueueVoice(marksmanPcm, 1.12f)
            WeaponCategory.MELEE -> {
                if (weapon == WeaponType.STAR_SABER) enqueueVoice(lightsaberSlashPcm, 1.05f)
                else enqueueVoice(karambitSlashPcm, 0.96f)
            }
        }
    }

    fun playDistantShot(category: WeaponCategory, distanceGain: Float) {
        val pcm = when (category) {
            WeaponCategory.SNIPER, WeaponCategory.MARKSMAN -> distantSniperPcm
            WeaponCategory.SHOTGUN -> distantShotgunPcm
            WeaponCategory.AR, WeaponCategory.LMG -> distantArPcm
            WeaponCategory.MELEE -> karambitSlashPcm
        }
        enqueueVoice(pcm, distanceGain.coerceIn(0.08f, 0.52f))
    }

    fun playReload(category: WeaponCategory) {
        if (category == WeaponCategory.MELEE) return
        val pcm = when (category) {
            WeaponCategory.SNIPER, WeaponCategory.MARKSMAN -> sniperReloadPcm
            WeaponCategory.SHOTGUN -> shotgunReloadPcm
            WeaponCategory.AR -> arReloadPcm
            WeaponCategory.LMG -> lmgReloadPcm
            WeaponCategory.MELEE -> return
        }
        enqueueVoice(pcm, 0.88f)
    }

    fun playInspect(category: WeaponCategory) {
        when (category) {
            WeaponCategory.MELEE -> enqueueVoice(karambitSwapPcm, 0.84f)
            WeaponCategory.SHOTGUN, WeaponCategory.LMG -> enqueueVoice(shotgunInspectPcm, 0.78f)
            else -> enqueueVoice(sniperInspectPcm, 0.78f)
        }
    }

    fun playSniperShot() = enqueueVoice(sniperPcm, 1.22f)
    fun playShotgunBlast() = enqueueVoice(shotgunPcm, 1.22f)
    fun playDistantShot(isSniper: Boolean, distanceGain: Float) =
        enqueueVoice(if (isSniper) distantSniperPcm else distantShotgunPcm, distanceGain.coerceIn(0.08f, 0.55f))
    fun playReload(isSniper: Boolean = true) =
        enqueueVoice(if (isSniper) sniperReloadPcm else shotgunReloadPcm, 0.88f)
    fun playSlide() = enqueueVoice(slidePcm, 0.72f)
    fun playJump() = enqueueVoice(jumpPcm, 0.55f)
    fun playFootstep() = enqueueVoice(footstepPcm, 0.42f)
    fun playKillConfirm() = enqueueVoice(killConfirmPcm, 0.88f)
    fun playAdsZoom(zoomingIn: Boolean) = enqueueVoice(if (zoomingIn) adsInPcm else adsOutPcm, 0.62f)
    fun playWeaponSwap(weapon: WeaponType? = null) {
        when (weapon) {
            WeaponType.STAR_SABER -> enqueueVoice(lightsaberIgnitePcm, 0.92f)
            WeaponType.KARAMBIT -> enqueueVoice(karambitSwapPcm, 0.86f)
            else -> enqueueVoice(swapPcm, 0.78f)
        }
    }
    fun playInspect(isSniper: Boolean = true) =
        enqueueVoice(if (isSniper) sniperInspectPcm else shotgunInspectPcm, 0.78f)
    fun playUiClick() = enqueueVoice(uiClickPcm, 0.52f)

    fun playHitmarker(isHeadshot: Boolean) {
        if (!hitmarkerEnabled) return
        enqueueVoice(if (isHeadshot) headshotPcm else hitmarkerPcm, if (isHeadshot) 1.05f else 0.88f)
    }

    private fun enqueueVoice(pcm: ShortArray, gain: Float) {
        if (!running) return
        if (masterVolume * sfxVolume * gain <= 0.01f) return
        synchronized(voiceLock) {
            if (activeVoices.size >= 16) {
                activeVoices.removeAt(0)
            }
            activeVoices.add(ActiveVoice(pcm = pcm, pos = 0, gain = gain))
        }
    }

    private fun synthesizeSniperShot(): ShortArray {
        // DL-Q33 Lotus Flames: 50-cal cannon punch + crystalline lotus flame crackle + asylum hall echo + 4-stage bolt rack
        val len = (sampleRate * 0.96f).toInt()
        val out = ShortArray(len)
        val rng = Random(101)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val punch = sin(2.0 * PI * (170.0 * exp(-t * 17.0) + 38.0) * t).toFloat() * exp(-t * 7.8f)
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 24f)
            // Fiery lotus harmonic resonance sweep
            val lotusFlare = sin(2.0 * PI * (560.0 * exp(-t * 6.5) + 180.0) * t).toFloat() * exp(-t * 9.5f) * 0.34f
            // Multi-tap Sanitarium hall echo
            val echo1 = if (t in 0.11f..0.34f) (rng.nextFloat() * 2f - 1f) * exp(-(t - 0.11f) * 9.5f) * 0.24f else 0f
            val tail = (rng.nextFloat() * 2f - 1f) * exp(-t * 3.6f) * 0.38f
            lp = lp * 0.86f + tail * 0.14f

            // 4-stage steel bolt pull & lock cycle synced with 3D bolt animation
            val bt = t - 0.42f
            val bolt = when {
                bt in 0f..0.045f -> sin(2.0 * PI * 2750.0 * bt).toFloat() * exp(-bt * 85f) * 0.36f
                bt in 0.06f..0.13f -> {
                    val b2 = bt - 0.06f
                    ((rng.nextFloat() - 0.5f) * 0.55f + sin(2.0 * PI * 1950.0 * b2).toFloat() * 0.5f) * exp(-b2 * 55f) * 0.42f
                }
                bt in 0.20f..0.27f -> {
                    val b3 = bt - 0.20f
                    (sin(2.0 * PI * 2250.0 * b3).toFloat() * 0.65f + (rng.nextFloat() - 0.5f) * 0.4f) * exp(-b3 * 65f) * 0.45f
                }
                else -> 0f
            }

            val sample = (punch * 0.92f + crack * 0.82f + lotusFlare + echo1 + lp + bolt).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeShotgunBlast(): ShortArray {
        // KRM-262 Glorious Blaze: Heavy 12-gauge chest thump + blaze thruster roar + mechanical pump rack
        val len = (sampleRate * 0.72f).toInt()
        val out = ShortArray(len)
        val rng = Random(202)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val subBoom = sin(2.0 * PI * (126.0 * exp(-t * 13.0) + 34.0) * t).toFloat() * exp(-t * 8.5f)
            val blast = (rng.nextFloat() * 2f - 1f) * exp(-t * 10.5f)
            lp = lp * 0.70f + blast * 0.30f

            // Signature Glorious Blaze fiery thruster jet hiss immediately after shot
            val jet = if (t in 0.02f..0.26f) {
                val jt = t - 0.02f
                (sin(2.0 * PI * (310.0 - jt * 420.0) * jt).toFloat() * 0.32f +
                    (rng.nextFloat() * 2f - 1f) * 0.38f) * exp(-jt * 7.5f)
            } else 0f

            // Heavy mechanical KRM-262 pump rack-back & lock-forward
            val pt = t - 0.27f
            val pump = when {
                pt in 0f..0.06f -> ((rng.nextFloat() * 2f - 1f) * 0.70f + sin(2.0 * PI * 1480.0 * pt).toFloat() * 0.45f) * exp(-pt * 60f) * 0.52f
                pt in 0.11f..0.19f -> {
                    val pt2 = pt - 0.11f
                    (sin(2.0 * PI * 1980.0 * pt2).toFloat() * 0.58f + (rng.nextFloat() - 0.5f) * 0.55f) * exp(-pt2 * 64f) * 0.48f
                }
                else -> 0f
            }

            val sample = (subBoom * 0.92f + lp * 0.96f + jet + pump).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeDistantShot(isSniper: Boolean): ShortArray {
        val len = (sampleRate * 0.42f).toInt()
        val out = ShortArray(len)
        val rng = Random(if (isSniper) 211 else 212)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val thump = sin(2.0 * PI * (if (isSniper) 130.0 else 92.0) * exp(-t * 8.0) * t).toFloat() * exp(-t * 10f)
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 15f)
            lp = lp * 0.85f + crack * 0.15f
            val s = (thump * 0.55f + lp * 0.70f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHitmarker(isHeadshot: Boolean): ShortArray {
        val len = (sampleRate * 0.11f).toInt()
        val out = ShortArray(len)
        val f1 = if (isHeadshot) 2950.0 else 1980.0
        val f2 = if (isHeadshot) 4400.0 else 2620.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 42f)
            val crunch = if (isHeadshot && t < 0.03f) sin(2.0 * PI * 1120.0 * t).toFloat() * 0.35f else 0f
            val tone = (sin(2.0 * PI * f1 * t) + 0.75 * sin(2.0 * PI * f2 * t)).toFloat() * 0.58f * env + crunch
            out[i] = (tone.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSniperReload(): ShortArray {
        val len = (sampleRate * 0.62f).toInt()
        val out = ShortArray(len)
        val rng = Random(303)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val c1 = if (t < 0.06f) sin(2.0 * PI * 1700.0 * t).toFloat() * exp(-t * 75f) * 0.72f else 0f
            val c2 = if (t in 0.22f..0.33f) {
                val t2 = t - 0.22f
                (sin(2.0 * PI * 2250.0 * t2).toFloat() + (rng.nextFloat() - 0.5f) * 0.45f) * exp(-t2 * 58f) * 0.85f
            } else 0f
            val c3 = if (t in 0.44f..0.58f) {
                val t3 = t - 0.44f
                (sin(2.0 * PI * 2650.0 * t3).toFloat() * 0.62f + (rng.nextFloat() - 0.5f) * 0.5f) * exp(-t3 * 52f) * 0.88f
            } else 0f
            out[i] = ((c1 + c2 + c3).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeShotgunReload(): ShortArray {
        val len = (sampleRate * 0.64f).toInt()
        val out = ShortArray(len)
        val rng = Random(309)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            // Two crisp shell feeds + heavy KRM-262 mecha rack
            val s1 = if (t in 0f..0.08f) (sin(2.0 * PI * 1280.0 * t).toFloat() + (rng.nextFloat() - 0.5f) * 0.5f) * exp(-t * 58f) * 0.75f else 0f
            val s2 = if (t in 0.17f..0.25f) {
                val t2 = t - 0.17f
                (sin(2.0 * PI * 1360.0 * t2).toFloat() + (rng.nextFloat() - 0.5f) * 0.5f) * exp(-t2 * 58f) * 0.75f
            } else 0f
            val rack = if (t in 0.36f..0.56f) {
                val tr = t - 0.36f
                (sin(2.0 * PI * 1850.0 * tr).toFloat() * 0.5f + (rng.nextFloat() - 0.5f) * 0.7f) * exp(-tr * 34f) * 0.85f
            } else 0f
            out[i] = ((s1 + s2 + rack).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSlide(): ShortArray {
        val len = (sampleRate * 0.42f).toInt()
        val out = ShortArray(len)
        val rng = Random(404)
        var bp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (t / 0.42f)).toFloat() * exp(-t * 2.1f)
            val n = rng.nextFloat() * 2f - 1f
            bp = bp * 0.78f + n * 0.22f
            out[i] = ((bp * env * 0.72f).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeJump(): ShortArray {
        val len = (sampleRate * 0.14f).toInt()
        val out = ShortArray(len)
        val rng = Random(415)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val thud = sin(2.0 * PI * (160.0 - t * 420.0) * t).toFloat() * exp(-t * 24f)
            val rustle = (rng.nextFloat() * 2f - 1f) * exp(-t * 32f) * 0.25f
            out[i] = ((thud * 0.65f + rustle).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeFootstep(): ShortArray {
        val len = (sampleRate * 0.10f).toInt()
        val out = ShortArray(len)
        val rng = Random(505)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val thud = sin(2.0 * PI * 118.0 * t).toFloat() * exp(-t * 34f)
            val grit = (rng.nextFloat() * 2f - 1f) * exp(-t * 45f) * 0.35f
            out[i] = ((thud * 0.68f + grit).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeKillConfirm(): ShortArray {
        val len = (sampleRate * 0.28f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val f = if (t < 0.09f) 987.8 else 1480.0
            val env = exp(-t * 11f)
            val s = (sin(2.0 * PI * f * t) + 0.35 * sin(2.0 * PI * f * 2.0 * t)).toFloat() * env * 0.58f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeAds(zoomingIn: Boolean): ShortArray {
        val len = (sampleRate * 0.14f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val f = if (zoomingIn) 420.0 + t * 2400.0 else 780.0 - t * 2100.0
            val env = exp(-t * 26f)
            val s = sin(2.0 * PI * f * t).toFloat() * env * 0.45f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSwap(): ShortArray {
        val len = (sampleRate * 0.16f).toInt()
        val out = ShortArray(len)
        val rng = Random(606)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val click = sin(2.0 * PI * 1420.0 * t).toFloat() * exp(-t * 42f)
            val slide = (rng.nextFloat() * 2f - 1f) * exp(-t * 28f) * 0.35f
            out[i] = ((click * 0.55f + slide).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSniperInspect(): ShortArray {
        // Lotus Flame chime + burning ember shimmer + metallic bolt ring
        val len = (sampleRate * 0.60f).toInt()
        val out = ShortArray(len)
        val rng = Random(701)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (t / 0.60f)).toFloat() * exp(-t * 2.8f)
            val chime = (sin(2.0 * PI * 784.0 * t) * 0.45 +
                sin(2.0 * PI * 1175.0 * t) * 0.38 +
                sin(2.0 * PI * 1568.0 * t) * 0.28).toFloat()
            val flame = (rng.nextFloat() * 2f - 1f) * exp(-t * 4.2f) * 0.16f
            out[i] = (((chime * env * 0.58f) + flame).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeShotgunInspect(): ShortArray {
        // Glorious Blaze mecha armor latch + turbine ignition spool
        val len = (sampleRate * 0.56f).toInt()
        val out = ShortArray(len)
        val rng = Random(702)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val latch = if (t < 0.05f) sin(2.0 * PI * 1920.0 * t).toFloat() * exp(-t * 68f) * 0.6f else 0f
            val turbine = sin(2.0 * PI * (180.0 + t * 520.0) * t).toFloat() * sin(PI * (t / 0.56f)).toFloat() * 0.42f
            val jet = (rng.nextFloat() * 2f - 1f) * sin(PI * (t / 0.56f)).toFloat() * 0.22f
            out[i] = ((latch + turbine + jet).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeUiClick(): ShortArray {
        val len = (sampleRate * 0.045f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val s = sin(2.0 * PI * 1650.0 * t).toFloat() * exp(-t * 95f) * 0.55f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeArShot(): ShortArray {
        val len = (sampleRate * 0.22f).toInt()
        val out = ShortArray(len)
        val rng = Random(801)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val punch = sin(2.0 * PI * (215.0 * exp(-t * 28.0) + 52.0) * t).toFloat() * exp(-t * 22f)
            val snap = (rng.nextFloat() * 2f - 1f) * exp(-t * 34f)
            val tail = (rng.nextFloat() * 2f - 1f) * exp(-t * 11f) * 0.36f
            lp = lp * 0.72f + tail * 0.28f
            val boltClack = if (t in 0.032f..0.065f) {
                sin(2.0 * PI * 2100.0 * (t - 0.032f)).toFloat() * exp(-(t - 0.032f) * 90f) * 0.28f
            } else 0f
            val s = (punch * 0.85f + snap * 0.76f + lp + boltClack).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLmgShot(): ShortArray {
        val len = (sampleRate * 0.26f).toInt()
        val out = ShortArray(len)
        val rng = Random(802)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val punch = sin(2.0 * PI * (162.0 * exp(-t * 20.0) + 42.0) * t).toFloat() * exp(-t * 16f)
            val bark = (rng.nextFloat() * 2f - 1f) * exp(-t * 26f)
            val tail = (rng.nextFloat() * 2f - 1f) * exp(-t * 8.5f) * 0.44f
            lp = lp * 0.78f + tail * 0.22f
            val linkClink = if (t in 0.04f..0.08f) {
                sin(2.0 * PI * 3200.0 * (t - 0.04f)).toFloat() * exp(-(t - 0.04f) * 110f) * 0.22f
            } else 0f
            val s = (punch * 0.90f + bark * 0.80f + lp + linkClink).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeMarksmanShot(): ShortArray {
        val len = (sampleRate * 0.44f).toInt()
        val out = ShortArray(len)
        val rng = Random(803)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val punch = sin(2.0 * PI * (190.0 * exp(-t * 21.0) + 44.0) * t).toFloat() * exp(-t * 11f)
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 28f)
            val echo = (rng.nextFloat() * 2f - 1f) * exp(-t * 5.2f) * 0.34f
            lp = lp * 0.82f + echo * 0.18f
            val ping = if (t in 0.05f..0.18f) {
                sin(2.0 * PI * 2880.0 * (t - 0.05f)).toFloat() * exp(-(t - 0.05f) * 28f) * 0.18f
            } else 0f
            val s = (punch * 0.92f + crack * 0.86f + lp + ping).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeArReload(): ShortArray {
        val len = (sampleRate * 0.58f).toInt()
        val out = ShortArray(len)
        val rng = Random(804)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val magOut = if (t < 0.07f) (sin(2.0 * PI * 1450.0 * t).toFloat() + (rng.nextFloat() - 0.5f) * 0.5f) * exp(-t * 55f) * 0.72f else 0f
            val magIn = if (t in 0.24f..0.34f) {
                val t2 = t - 0.24f
                (sin(2.0 * PI * 1850.0 * t2).toFloat() + (rng.nextFloat() - 0.5f) * 0.45f) * exp(-t2 * 52f) * 0.86f
            } else 0f
            val boltRelease = if (t in 0.44f..0.54f) {
                val t3 = t - 0.44f
                sin(2.0 * PI * 2550.0 * t3).toFloat() * exp(-t3 * 65f) * 0.82f
            } else 0f
            out[i] = ((magOut + magIn + boltRelease).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLmgReload(): ShortArray {
        val len = (sampleRate * 0.74f).toInt()
        val out = ShortArray(len)
        val rng = Random(805)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val latch = if (t < 0.08f) sin(2.0 * PI * 1120.0 * t).toFloat() * exp(-t * 48f) * 0.75f else 0f
            val beltFeed = if (t in 0.25f..0.40f) {
                val t2 = t - 0.25f
                ((rng.nextFloat() - 0.5f) * 0.65f + sin(2.0 * PI * 2240.0 * t2).toFloat() * 0.45f) * exp(-t2 * 36f) * 0.78f
            } else 0f
            val coverSlam = if (t in 0.54f..0.69f) {
                val t3 = t - 0.54f
                (sin(2.0 * PI * 940.0 * t3).toFloat() + (rng.nextFloat() - 0.5f) * 0.5f) * exp(-t3 * 42f) * 0.92f
            } else 0f
            out[i] = ((latch + beltFeed + coverSlam).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeKarambitSlash(): ShortArray {
        val len = (sampleRate * 0.24f).toInt()
        val out = ShortArray(len)
        val rng = Random(911)
        var bp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (t / 0.24f)).toFloat() * exp(-t * 4.5f)
            val air = rng.nextFloat() * 2f - 1f
            bp = bp * 0.64f + air * 0.36f
            val shing = sin(2.0 * PI * (2600.0 + t * 2400.0) * t).toFloat() * exp(-t * 18f) * 0.32f
            val s = ((bp * 0.92f + shing) * env * 1.1f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLightsaberSlash(): ShortArray {
        val len = (sampleRate * 0.34f).toInt()
        val out = ShortArray(len)
        val rng = Random(912)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (t / 0.34f)).toFloat() * exp(-t * 2.2f)
            // Classic plasma Doppler hum + crackle
            val freq = 108.0 + 95.0 * sin(PI * (t / 0.34f))
            val hum = (sin(2.0 * PI * freq * t) * 0.65 +
                sin(2.0 * PI * freq * 2.0 * t) * 0.28 +
                sin(2.0 * PI * freq * 3.0 * t) * 0.14).toFloat()
            val crackle = (rng.nextFloat() * 2f - 1f) * exp(-t * 14f) * 0.28f
            val s = ((hum * env + crackle) * 0.95f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeKarambitSwap(): ShortArray {
        val len = (sampleRate * 0.28f).toInt()
        val out = ShortArray(len)
        val rng = Random(913)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val spinAir = (rng.nextFloat() * 2f - 1f) * sin(PI * (t / 0.28f)).toFloat() * 0.30f
            val ringPing = if (t in 0.08f..0.24f) {
                val rt = t - 0.08f
                (sin(2.0 * PI * 3400.0 * rt) * 0.55 + sin(2.0 * PI * 5100.0 * rt) * 0.35).toFloat() * exp(-rt * 22f)
            } else 0f
            val lock = if (t < 0.05f) sin(2.0 * PI * 1820.0 * t).toFloat() * exp(-t * 60f) * 0.45f else 0f
            out[i] = ((spinAir + ringPing + lock).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLightsaberIgnite(): ShortArray {
        // Plasma snap-hiss ignition burst settling into low kyber crystal hum
        val len = (sampleRate * 0.44f).toInt()
        val out = ShortArray(len)
        val rng = Random(914)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val snap = (rng.nextFloat() * 2f - 1f) * exp(-t * 20f) * 0.72f
            val hissSweep = sin(2.0 * PI * (1240.0 * exp(-t * 7.0) + 122.0) * t).toFloat() * exp(-t * 5.2f) * 0.55f
            val humEnv = (t / 0.08f).coerceAtMost(1f) * exp(-(t - 0.08f).coerceAtLeast(0f) * 2.8f)
            val hum = (sin(2.0 * PI * 116.0 * t) * 0.55 + sin(2.0 * PI * 232.0 * t) * 0.22).toFloat() * humEnv
            out[i] = ((snap + hissSweep + hum).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
