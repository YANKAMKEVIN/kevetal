package dev.kevin.kevetal.palette

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/** Daltonismes simulés (Machado, Oliveira et Fernandes, 2009, sévérité 1). */
enum class Vision(
    val matrix: Array<DoubleArray>,
) {
    NORMAL(arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))),
    PROTAN(
        arrayOf(
            doubleArrayOf(0.152286, 1.052583, -0.204868),
            doubleArrayOf(0.114503, 0.786281, 0.099216),
            doubleArrayOf(-0.003882, -0.048116, 1.051998),
        ),
    ),
    DEUTAN(
        arrayOf(
            doubleArrayOf(0.367322, 0.860646, -0.227968),
            doubleArrayOf(0.280085, 0.672501, 0.047413),
            doubleArrayOf(-0.011820, 0.042940, 0.968881),
        ),
    ),
    TRITAN(
        arrayOf(
            doubleArrayOf(1.255528, -0.076749, -0.178779),
            doubleArrayOf(-0.078411, 0.930809, 0.147602),
            doubleArrayOf(0.004733, 0.691367, 0.303900),
        ),
    ),
}

/** Calculs de couleur : contraste WCAG, simulation des daltonismes, écart ΔE (CIE 1976). */
object ColorMath {
    private fun channel(
        argb: Long,
        shift: Int,
    ): Double = ((argb shr shift) and 0xFF).toDouble() / 255

    private fun linear(c: Double): Double = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    fun linearRgb(argb: Long): DoubleArray = doubleArrayOf(linear(channel(argb, 16)), linear(channel(argb, 8)), linear(channel(argb, 0)))

    fun luminance(argb: Long): Double = linearRgb(argb).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val hi = maxOf(luminance(a), luminance(b))
        val lo = minOf(luminance(a), luminance(b))
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Couleur telle que la voit une personne de vision [vision], dans l'espace Lab. */
    fun seen(
        argb: Long,
        vision: Vision,
    ): DoubleArray {
        val v = linearRgb(argb)
        val m = vision.matrix
        val s = DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
        return lab(s)
    }

    fun deltaE(
        a: Long,
        b: Long,
        vision: Vision = Vision.NORMAL,
    ): Double {
        val x = seen(a, vision)
        val y = seen(b, vision)
        return sqrt((0..2).sumOf { (x[it] - y[it]).pow(2) })
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > EPSILON) cbrt(t) else KAPPA * t + OFFSET
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / WHITE_X)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / WHITE_Z)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private const val EPSILON = 0.008856
    private const val KAPPA = 7.787
    private const val OFFSET = 16.0 / 116
    private const val WHITE_X = 0.95047
    private const val WHITE_Z = 1.08883
}
