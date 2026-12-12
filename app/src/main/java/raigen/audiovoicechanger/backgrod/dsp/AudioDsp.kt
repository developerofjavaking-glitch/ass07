package raigen.audiovoicechanger.backgrod.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import raigen.audiovoicechanger.backgrod.model.VoiceParams

class FastFFT(private val n: Int) {
    private val bits = Integer.numberOfTrailingZeros(n)
    private val cosTable = FloatArray(n / 2)
    private val sinTable = FloatArray(n / 2)

    init {
        require(n > 0 && (n and (n - 1)) == 0) { "FFT size must be power of 2" }
        for (i in 0 until n / 2) {
            val angle = -2.0 * PI * i / n
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }
    }

    fun transform(re: FloatArray, im: FloatArray, inverse: Boolean = false) {
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val step = n / len
            for (i in 0 until n step len) {
                var k = 0
                for (m in 0 until halfLen) {
                    val idx = i + m
                    val idx2 = idx + halfLen
                    val c = cosTable[k]
                    val s = if (inverse) -sinTable[k] else sinTable[k]
                    val tre = re[idx2] * c - im[idx2] * s
                    val tim = re[idx2] * s + im[idx2] * c
                    re[idx2] = re[idx] - tre
                    im[idx2] = im[idx] - tim
                    re[idx] += tre
                    im[idx] += tim
                    k += step
                }
            }
            len = len shl 1
        }

        if (inverse) {
            val invN = 1f / n
            for (i in 0 until n) {
                re[i] *= invN
                im[i] *= invN
            }
        }
    }
}

class Biquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun reset() {
        z1 = 0f
        z2 = 0f
    }

    private fun setNorm(b0d: Double, b1d: Double, b2d: Double, a0d: Double, a1d: Double, a2d: Double) {
        b0 = (b0d / a0d).toFloat()
        b1 = (b1d / a0d).toFloat()
        b2 = (b2d / a0d).toFloat()
        a1 = (a1d / a0d).toFloat()
        a2 = (a2d / a0d).toFloat()
    }

    fun setHighPass(freq: Float, fs: Float, q: Float = 0.707f) {
        val f = freq.coerceIn(15f, fs * 0.45f)
        val w0 = 2.0 * PI * f / fs
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        setNorm((1 + cosW) / 2, -(1 + cosW), (1 + cosW) / 2, 1 + alpha, -2 * cosW, 1 - alpha)
    }

    fun setLowPass(freq: Float, fs: Float, q: Float = 0.707f) {
        val f = freq.coerceIn(40f, fs * 0.45f)
        val w0 = 2.0 * PI * f / fs
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        setNorm((1 - cosW) / 2, 1 - cosW, (1 - cosW) / 2, 1 + alpha, -2 * cosW, 1 - alpha)
    }

    fun setLowShelf(freq: Float, fs: Float, gainDb: Float) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq.coerceIn(20f, fs * 0.45f) / fs
        val cosW = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val sq = 2.0 * sqrt(a) * alpha
        setNorm(
            a * ((a + 1) - (a - 1) * cosW + sq),
            2 * a * ((a - 1) - (a + 1) * cosW),
            a * ((a + 1) - (a - 1) * cosW - sq),
            (a + 1) + (a - 1) * cosW + sq,
            -2 * ((a - 1) + (a + 1) * cosW),
            (a + 1) + (a - 1) * cosW - sq
        )
    }

    fun setHighShelf(freq: Float, fs: Float, gainDb: Float) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq.coerceIn(200f, fs * 0.45f) / fs
        val cosW = cos(w0)
        val alpha = sin(w0) / 2.0 * sqrt(2.0)
        val sq = 2.0 * sqrt(a) * alpha
        setNorm(
            a * ((a + 1) + (a - 1) * cosW + sq),
            -2 * a * ((a - 1) + (a + 1) * cosW),
            a * ((a + 1) + (a - 1) * cosW - sq),
            (a + 1) - (a - 1) * cosW + sq,
            2 * ((a - 1) - (a + 1) * cosW),
            (a + 1) - (a - 1) * cosW - sq
        )
    }

    fun setPeaking(freq: Float, fs: Float, gainDb: Float, q: Float = 0.9f) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq.coerceIn(40f, fs * 0.45f) / fs
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        setNorm(
            1 + alpha * a,
            -2 * cosW,
            1 - alpha * a,
            1 + alpha / a,
            -2 * cosW,
            1 - alpha / a
        )
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }
}

class FormantVoiceProcessor(private val sampleRate: Int = 48000) {
    private val n = 1024
    private val halfN = n / 2
    private val hop = 256
    private val fft = FastFFT(n)
    private val win = FloatArray(n) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / n))).toFloat()
    }
    private val inBuf = FloatArray(n)
    private val outAccum = FloatArray(n)
    private val hopOut = FloatArray(hop)
    private val re = FloatArray(n)
    private val im = FloatArray(n)
    private val mag = FloatArray(halfN + 1)
    private val phase = FloatArray(halfN + 1)
    private val prevPhase = FloatArray(halfN + 1)
    private val prevOutPhase = FloatArray(halfN + 1)
    private val synRe = FloatArray(n)
    private val synIm = FloatArray(n)

    private val hp = Biquad()
    private val lowShelf = Biquad()
    private val softAir = Biquad()
    private val radioLp = Biquad()

    private val eSize = 16384
    private val eBuf = FloatArray(eSize)
    private var eWp = 0
    private var rmPhase = 0.0
    private var gateEnv = 0f
    private var hopIdx = 0
    private var lastParams: VoiceParams? = null

    private fun updateFilters(params: VoiceParams) {
        if (lastParams == params) return
        lastParams = params
        val fs = sampleRate.toFloat()
        hp.setHighPass(params.hpHz.toFloat(), fs)
        lowShelf.setLowShelf(180f, fs, params.bassDb)
        softAir.setHighShelf(5500f, fs, -params.softness * 9f)
        radioLp.setLowPass(if (params.radioBand) 2600f else 18000f, fs)
    }

    fun reset() {
        inBuf.fill(0f)
        outAccum.fill(0f)
        hopOut.fill(0f)
        prevPhase.fill(0f)
        prevOutPhase.fill(0f)
        eBuf.fill(0f)
        hp.reset()
        lowShelf.reset()
        softAir.reset()
        radioLp.reset()
        hopIdx = 0
        eWp = 0
        rmPhase = 0.0
        gateEnv = 0f
    }

    private fun processHop(params: VoiceParams) {
        for (i in 0 until n) {
            re[i] = inBuf[i] * win[i]
            im[i] = 0f
        }
        fft.transform(re, im, inverse = false)

        val pitchRatio = 2f.pow(params.pitchSt / 12f).coerceIn(0.45f, 2.4f)
        val formantRatio = 2f.pow(params.formantSt / 12f).coerceIn(0.55f, 1.9f)
        val expStep = (2.0 * PI * hop / n).toFloat()

        for (k in 0..halfN) {
            mag[k] = hypot(re[k], im[k])
            phase[k] = atan2(im[k], re[k])
        }

        synRe.fill(0f)
        synIm.fill(0f)

        for (kOut in 1 until halfN) {
            val kInF = kOut / pitchRatio
            val kIn = kInF.roundToInt()
            if (kIn in 1 until halfN) {
                val m = mag[kIn]
                val formK = (kOut / formantRatio).roundToInt().coerceIn(1, halfN - 1)
                val origEnv = mag[kIn].coerceAtLeast(1e-4f)
                val targetEnv = mag[formK].coerceAtLeast(1e-4f)
                val shapedMag = m * (targetEnv / origEnv).coerceIn(0.45f, 2.2f)

                var dPhi = phase[kIn] - prevPhase[kIn] - kIn * expStep
                while (dPhi > PI) dPhi -= (2 * PI).toFloat()
                while (dPhi < -PI) dPhi += (2 * PI).toFloat()
                val trueFreq = kIn * expStep + dPhi
                val outPhi = prevOutPhase[kOut] + trueFreq * pitchRatio
                prevOutPhase[kOut] = outPhi
                synRe[kOut] = shapedMag * cos(outPhi)
                synIm[kOut] = shapedMag * sin(outPhi)
            }
        }
        for (k in 0..halfN) {
            prevPhase[k] = phase[k]
        }
        for (k in 1 until halfN) {
            synRe[n - k] = synRe[k]
            synIm[n - k] = -synIm[k]
        }

        fft.transform(synRe, synIm, inverse = true)
        val scale = 0.65f
        for (i in 0 until n) {
            outAccum[i] += synRe[i] * win[i] * scale
        }

        for (i in 0 until hop) {
            var s = outAccum[i]
            s = hp.process(s)
            s = lowShelf.process(s)
            if (params.softness > 0.01f) s = softAir.process(s)
            if (params.radioBand) s = radioLp.process(s)

            if (params.ringHz > 0) {
                rmPhase += 2.0 * PI * params.ringHz / sampleRate
                if (rmPhase > 2.0 * PI) rmPhase -= 2.0 * PI
                s *= (0.45f + 0.55f * sin(rmPhase).toFloat())
            }
            if (params.drive > 0.01f) {
                val drv = 1f + params.drive * 6f
                s = tanh((s * drv).toDouble()).toFloat() / drv
            }
            if (params.echoMix > 0.01f) {
                val delayed = eBuf[(eWp - 4200 + eSize) % eSize]
                eBuf[eWp] = s + delayed * 0.35f
                eWp = (eWp + 1) % eSize
                s = s * (1f - params.echoMix * 0.4f) + delayed * params.echoMix
            }
            hopOut[i] = (s * params.gain).coerceIn(-0.98f, 0.98f)
        }

        System.arraycopy(outAccum, hop, outAccum, 0, n - hop)
        outAccum.fill(0f, n - hop, n)
    }

    fun processMonoFrame(input: ShortArray, output: ShortArray, count: Int, params: VoiceParams, bypass: Boolean): Float {
        updateFilters(params)
        var peak = 0f
        val thresh = 10f.pow(params.gateDb / 20f)
        for (i in 0 until count) {
            val raw = input[i] / 32768f
            val absRaw = abs(raw)
            gateEnv = gateEnv * 0.995f + absRaw * 0.005f
            val gated = if (gateEnv < thresh) raw * 0.1f else raw

            if (bypass) {
                val s = (gated * params.gain.coerceAtMost(1.3f)).coerceIn(-0.98f, 0.98f)
                output[i] = (s * 32767f).toInt().toShort()
                peak = max(peak, abs(s))
            } else {
                System.arraycopy(inBuf, 1, inBuf, 0, n - 1)
                inBuf[n - 1] = gated
                val outSample = hopOut[hopIdx]
                hopIdx++
                if (hopIdx >= hop) {
                    processHop(params)
                    hopIdx = 0
                }
                output[i] = (outSample * 32767f).toInt().toShort()
                peak = max(peak, abs(outSample))
            }
        }
        return min(1f, peak * 1.6f)
    }
}
