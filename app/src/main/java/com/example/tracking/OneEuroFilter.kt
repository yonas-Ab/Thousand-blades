package com.example.tracking

import kotlin.math.PI
import kotlin.math.abs

/**
 * One Euro Filter (Casiez et al., 2012) for jitter-free, low-latency real-time hand tracking.
 * Heavy smoothing when hand holds still, instantaneous tracking during fast slashes and aims.
 */
class OneEuroFilter(
    private val minCutoff: Float = 1.4f,
    private val beta: Float = 0.08f,
    private val dCutoff: Float = 1.0f,
) {
    private var prevValue: Float = 0f
    private var prevDerivative: Float = 0f
    private var prevTimeSec: Double = -1.0

    fun reset() {
        prevTimeSec = -1.0
        prevDerivative = 0f
    }

    fun filter(value: Float, timestampSec: Double): Float {
        if (prevTimeSec < 0.0) {
            prevValue = value
            prevDerivative = 0f
            prevTimeSec = timestampSec
            return value
        }
        val dt = (timestampSec - prevTimeSec).toFloat().coerceIn(0.002f, 0.25f)
        prevTimeSec = timestampSec

        val dx = (value - prevValue) / dt
        val aD = smoothingFactor(dt, dCutoff)
        val edx = exponentialSmooth(aD, dx, prevDerivative)
        prevDerivative = edx

        val cutoff = minCutoff + beta * abs(edx)
        val a = smoothingFactor(dt, cutoff)
        val smoothed = exponentialSmooth(a, value, prevValue)
        prevValue = smoothed
        return smoothed
    }

    private fun smoothingFactor(dt: Float, cutoff: Float): Float {
        val r = (2.0 * PI * cutoff * dt).toFloat()
        return r / (r + 1f)
    }

    private fun exponentialSmooth(alpha: Float, current: Float, previous: Float): Float {
        return alpha * current + (1f - alpha) * previous
    }
}

class Point2DOneEuroFilter(
    minCutoff: Float = 1.6f,
    beta: Float = 0.14f,
) {
    private val fx = OneEuroFilter(minCutoff = minCutoff, beta = beta)
    private val fy = OneEuroFilter(minCutoff = minCutoff, beta = beta)

    fun reset() {
        fx.reset()
        fy.reset()
    }

    fun filter(x: Float, y: Float, timestampSec: Double): Pair<Float, Float> {
        return fx.filter(x, timestampSec) to fy.filter(y, timestampSec)
    }
}
