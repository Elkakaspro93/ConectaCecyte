package com.conectacecyte.app.ocr

import android.graphics.Bitmap

/** Posiciones (en píxeles) de las líneas verticales (xs) y horizontales (ys) de la tabla. */
data class GridLines(val xs: List<Float>, val ys: List<Float>)

/**
 * Detecta los bordes de una tabla (como la exportada desde Excel) buscando filas y columnas de
 * píxeles oscuros casi continuas. Con las líneas se conocen las celdas exactas, sin adivinar por
 * la posición del texto. Si la imagen no tiene una cuadrícula clara devuelve null y el parser
 * usa el método basado en texto.
 */
object GridDetector {

    fun detect(bmp: Bitmap): GridLines? {
        val w = bmp.width
        val h = bmp.height
        if (w < 200 || h < 200) return null

        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        var sum = 0L
        for (p in px) sum += lum(p)
        val darkBackground = sum / px.size < 110

        val rowCount = IntArray(h)
        val colCount = IntArray(w)
        val mask = BooleanArray(px.size)
        for (y in 0 until h) {
            val base = y * w
            for (x in 0 until w) {
                val l = lum(px[base + x])
                val on = if (darkBackground) l > 150 else l < 130
                if (on) {
                    mask[base + x] = true
                    rowCount[y]++
                }
            }
        }

        // 1) Líneas horizontales: filas casi completamente oscuras
        val maxRow = rowCount.max()
        if (maxRow < w * 0.35) return null
        val ys = clusters(rowCount, 0, h - 1, maxRow * 0.6)
        if (ys.size < 4) return null

        // 2) Líneas verticales: columnas oscuras dentro del alto de la tabla
        val top = ys.first().toInt().coerceIn(0, h - 1)
        val bottom = ys.last().toInt().coerceIn(top, h - 1)
        for (y in top..bottom) {
            val base = y * w
            for (x in 0 until w) if (mask[base + x]) colCount[x]++
        }
        val maxCol = colCount.max()
        if (maxCol < (bottom - top) * 0.5) return null
        val xs = clusters(colCount, 0, w - 1, maxCol * 0.6)
        if (xs.size < 4) return null

        return GridLines(xs, ys)
    }

    private fun lum(p: Int): Int =
        (((p shr 16) and 0xFF) * 299 + ((p shr 8) and 0xFF) * 587 + (p and 0xFF) * 114) / 1000

    /** Agrupa índices consecutivos que superan el umbral y devuelve el centro de cada grupo. */
    private fun clusters(counts: IntArray, from: Int, to: Int, threshold: Double): List<Float> {
        val out = mutableListOf<Float>()
        var start = -1
        var last = -1
        for (i in from..to) {
            if (counts[i] >= threshold) {
                if (start < 0) start = i
                last = i
            } else if (start >= 0 && i - last > 3) {
                out += (start + last) / 2f
                start = -1
            }
        }
        if (start >= 0) out += (start + last) / 2f
        return out
    }
}
