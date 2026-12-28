package com.conectacecyte.app.ocr

import com.conectacecyte.app.data.Cell
import com.conectacecyte.app.data.MAX_DAYS
import com.conectacecyte.app.data.Slot
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.data.parseHHmm
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max

/** Una palabra detectada por el OCR con su caja (coordenadas en píxeles de la imagen). */
data class OcrElement(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val cx: Float get() = (left + right) / 2f
    val cy: Float get() = (top + bottom) / 2f
    val height: Float get() = bottom - top
}

sealed interface ParseResult {
    data class Success(val timetable: Timetable, val usedGrid: Boolean) : ParseResult
    data class Failure(val reason: String) : ParseResult
}

/**
 * Reconstruye la tabla del horario (Hora | Lunes … Viernes) a partir del OCR.
 *
 *  1. Encuentra los encabezados de día (tolera errores de 1 letra).
 *  2. Geometría de la tabla:
 *     - con cuadrícula detectada (GridDetector): columnas y filas salen de las líneas reales;
 *     - sin cuadrícula (foto, capturas sin bordes): se estiman por la posición de encabezados y horas.
 *  3. Asigna cada palabra a su celda, separa materia / maestro y detecta la fila de RECESO.
 *  4. Corrige errores sueltos del OCR comparando con valores repetidos del mismo horario.
 */
object ScheduleParser {

    private val DAY_NAMES = listOf(
        "lunes" to 1, "martes" to 2, "miercoles" to 3,
        "jueves" to 4, "viernes" to 5, "sabado" to 6
    )
    private val TIME_RE = Regex("""^(\d{1,2})[:.;,](\d{2})$""")
    private val MARKS_RE = Regex("\\p{M}+")
    private val SPACES_RE = Regex("\\s+")
    private val GROUP_RE = Regex("""(?i)grupo\s*[:.\-]?\s*(.+)""")
    private val PERIOD_RE = Regex("""(?i)semestre\s*[:.\-]?\s*(.+)""")
    private const val DEFAULT_DURATION = 50

    private class RowInfo(val top: Float, val bottom: Float, val startMin: Int)

    private class Geometry(
        val lefts: Map<Int, Float>,
        val rights: Map<Int, Float>,
        val hourRight: Float,
        val rows: List<RowInfo>,
        val usedGrid: Boolean
    )

    fun parse(elements: List<OcrElement>, lines: List<String>, grid: GridLines?): ParseResult {
        if (elements.isEmpty()) return ParseResult.Failure("No se detectó texto en la imagen.")

        val headers = findHeaders(elements) ?: return noDays()
        val headerCy = median(headers.values.map { it.cy })
        val headerH = max(median(headers.values.map { it.height }), 8f)
        val headerBottom = headerCy + headerH / 2f

        val geo = grid?.let { gridGeometry(it, elements, headers, headerCy) }
            ?: textGeometry(elements, headers, headerBottom, headerH)
            ?: return ParseResult.Failure(
                "No encontré la columna de horas (12:20, 13:10…). Toma la foto con toda la tabla visible y de frente."
            )

        val rows = geo.rows
        val maxDay = geo.lefts.keys.max()

        // Palabras -> celdas
        val cells = HashMap<Pair<Int, Int>, MutableList<OcrElement>>()
        val rowText = Array(rows.size) { StringBuilder() }
        for (e in elements) {
            if (e.cy <= headerBottom || e.cx <= geo.hourRight) continue
            val r = rows.indexOfFirst { e.cy >= it.top && e.cy < it.bottom }
            if (r < 0) continue
            rowText[r].append(e.text)
            val day = geo.lefts.keys.firstOrNull { e.cx >= geo.lefts.getValue(it) && e.cx < geo.rights.getValue(it) }
                ?: continue
            cells.getOrPut(r to day) { mutableListOf() }.add(e)
        }

        // Duración típica de una fila (para la última fila o huecos raros)
        val diffs = rows.zipWithNext { a, b -> b.startMin - a.startMin }.filter { it in 1..120 }.sorted()
        val typical = if (diffs.isEmpty()) DEFAULT_DURATION else diffs[diffs.size / 2]

        var slots = rows.mapIndexed { r, row ->
            val next = rows.getOrNull(r + 1)?.startMin
            val end = if (next != null && next - row.startMin in 1..120) next else row.startMin + typical
            val rowNorm = normalize(rowText[r].toString())
            val isBreak = rowNorm.contains("receso") || rowNorm.contains("descanso")
            val rowCells = List(MAX_DAYS) { idx ->
                if (isBreak) Cell() else cells[r to (idx + 1)]?.let { splitCell(it) } ?: Cell()
            }
            Slot(startMin = row.startMin, endMin = end, isBreak = isBreak, cells = rowCells)
        }

        if (slots.none { s -> !s.isBreak && s.cells.any { !it.isEmpty } }) {
            return ParseResult.Failure(
                "Encontré la tabla pero no pude leer las materias. Prueba con una imagen más nítida o agrégalas a mano."
            )
        }

        slots = unify(slots, selector = { it.teacher }, rebuild = { c, v -> c.copy(teacher = v) }, minLen = 8, maxDist = 2, allowDigits = true)
        slots = unify(slots, selector = { it.subject }, rebuild = { c, v -> c.copy(subject = v) }, minLen = 7, maxDist = 1, allowDigits = false)

        val saturday = maxDay >= 6 && slots.any { !it.isBreak && !it.cells[5].isEmpty }
        val group = lines.firstNotNullOfOrNull { GROUP_RE.find(it)?.groupValues?.get(1)?.trim() }.orEmpty()
        val period = lines.firstNotNullOfOrNull { PERIOD_RE.find(it)?.groupValues?.get(1)?.trim() }.orEmpty()

        return ParseResult.Success(
            Timetable(days = if (saturday) 6 else 5, group = group, period = period, slots = slots),
            usedGrid = geo.usedGrid
        )
    }

    private fun noDays() = ParseResult.Failure(
        "No encontré los días de la semana (Lunes, Martes…). Asegúrate de que el encabezado de la tabla se vea completo y nítido."
    )

    // ------------------------------------------------------------------ encabezados

    private fun findHeaders(elements: List<OcrElement>): Map<Int, OcrElement>? {
        val candidates = mutableListOf<Pair<Int, OcrElement>>()
        for (e in elements) {
            val n = normalize(e.text)
            if (n.length < 4) continue
            val day = DAY_NAMES.firstOrNull { (name, _) -> levenshtein(n, name) <= 1 }?.second ?: continue
            candidates += day to e
        }
        if (candidates.size < 2) return null
        val medCy = median(candidates.map { it.second.cy })
        val headers = candidates
            .filter { abs(it.second.cy - medCy) <= it.second.height * 1.5f }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, v) -> v.minBy { abs(it.cy - medCy) } }
        return if (headers.size >= 2) headers else null
    }

    // ------------------------------------------------------------------ geometría con cuadrícula

    private fun gridGeometry(
        grid: GridLines,
        elements: List<OcrElement>,
        headers: Map<Int, OcrElement>,
        headerCy: Float
    ): Geometry? {
        val xs = grid.xs
        val ys = grid.ys
        if (xs.size < 4 || ys.size < 3) return null

        fun colIndex(x: Float): Int = (0 until xs.size - 1).firstOrNull { x >= xs[it] && x < xs[it + 1] } ?: -1

        // Cada encabezado debe caer en la columna "offset + día" (la columna 0 es "Hora")
        val offsets = headers.map { (day, e) -> colIndex(e.cx).let { if (it < 0) Int.MIN_VALUE else it - day } }.distinct()
        if (offsets.size != 1 || offsets.first() < 0) return null
        val offset = offsets.first()

        val maxDay = minOf(MAX_DAYS, xs.size - 2 - offset)
        if (maxDay < 2) return null
        val lefts = (1..maxDay).associateWith { xs[offset + it] }
        val rights = (1..maxDay).associateWith { xs[offset + it + 1] }
        val hourLeft = xs[offset]
        val hourRight = xs[offset + 1]

        val rows = mutableListOf<RowInfo>()
        for (i in 0 until ys.size - 1) {
            val top = ys[i]
            val bottom = ys[i + 1]
            if (top < headerCy) continue // título y fila de encabezado
            val hour = elements
                .filter { it.cx in hourLeft..hourRight && it.cy in top..bottom }
                .firstNotNullOfOrNull { timeOf(it.text) }
                ?: continue
            rows += RowInfo(top, bottom, hour)
        }
        if (rows.isEmpty()) return null
        return Geometry(lefts, rights, hourRight, rows, usedGrid = true)
    }

    // ------------------------------------------------------------------ geometría por texto (sin cuadrícula)

    private fun textGeometry(
        elements: List<OcrElement>,
        headers: Map<Int, OcrElement>,
        headerBottom: Float,
        headerH: Float
    ): Geometry? {
        val sorted = headers.toSortedMap()
        val firstIdx = sorted.firstKey()
        val lastIdx = sorted.lastKey()
        val spacing = (sorted.getValue(lastIdx).cx - sorted.getValue(firstIdx).cx) / (lastIdx - firstIdx)
        if (spacing < 20f) return null

        // Se extrapolan los días que no se leyeron (p. ej. un viernes tapado)
        val maxDay = max(5, lastIdx)
        val centers = (1..maxDay).associateWith { d ->
            sorted[d]?.cx ?: (sorted.getValue(firstIdx).cx + (d - firstIdx) * spacing)
        }
        val lefts = centers.mapValues { it.value - spacing / 2f }
        val rights = centers.mapValues { it.value + spacing / 2f }
        val tableLeft = lefts.getValue(1)

        class Hour(val cy: Float, val startMin: Int)
        val hours = ArrayList<Hour>()
        for (e in elements.sortedBy { it.cy }) {
            if (e.cx >= tableLeft || e.cy <= headerBottom) continue
            val t = timeOf(e.text) ?: continue
            if (hours.isNotEmpty() && e.cy - hours.last().cy < headerH) continue
            hours += Hour(e.cy, t)
        }
        if (hours.isEmpty()) return null

        val n = hours.size
        val rowH = if (n > 1) (hours.last().cy - hours.first().cy) / (n - 1) else headerH * 2.5f
        val rows = List(n) { i ->
            val top = if (i == 0) hours[0].cy - rowH / 2f else (hours[i - 1].cy + hours[i].cy) / 2f
            val bottom = if (i == n - 1) hours[i].cy + rowH / 2f else (hours[i].cy + hours[i + 1].cy) / 2f
            RowInfo(top, bottom, hours[i].startMin)
        }
        return Geometry(lefts, rights, tableLeft, rows, usedGrid = false)
    }

    // ------------------------------------------------------------------ celdas

    private fun timeOf(text: String): Int? {
        val m = TIME_RE.matchEntire(text.trim()) ?: return null
        return parseHHmm("${m.groupValues[1]}:${m.groupValues[2]}")
    }

    /** Separa materia y maestro a partir de las palabras de una celda. */
    private fun splitCell(els: List<OcrElement>): Cell {
        val medH = median(els.map { it.height })
        val lines = mutableListOf<MutableList<OcrElement>>()
        for (e in els.sortedBy { it.cy }) {
            val line = lines.lastOrNull()
            if (line != null && abs(e.cy - line.map { it.cy }.average().toFloat()) < medH * 0.6f) {
                line.add(e)
            } else {
                lines.add(mutableListOf(e))
            }
        }
        val texts = lines
            .map { l -> l.sortedBy { it.left }.joinToString(" ") { it.text }.replace(SPACES_RE, " ").trim() }
            .filter { it.isNotEmpty() }
        if (texts.isEmpty()) return Cell()

        val teacherIdx = texts.indexOfFirst {
            val n = normalize(it)
            n.startsWith("maestr") || n.startsWith("profesor") || n.startsWith("profa") || n.startsWith("profe")
        }
        val (subject, teacher) = when {
            teacherIdx >= 0 -> texts.take(teacherIdx).joinToString(" ") to texts.drop(teacherIdx).joinToString(" ")
            texts.size >= 2 -> texts.dropLast(1).joinToString(" ") to texts.last()
            else -> texts.first() to ""
        }
        return Cell(subject = subject, teacher = teacher)
    }

    /**
     * Corrige errores sueltos del OCR: si un texto aparece una sola vez y es casi igual a otro que
     * aparece 2+ veces (p. ej. "Maestra SONlA" vs "Maestra SONIA"), usa la versión repetida.
     * Las materias con dígitos no se tocan para no confundir "TO M4 S1" con "TO M4 S2".
     */
    private fun unify(
        slots: List<Slot>,
        selector: (Cell) -> String,
        rebuild: (Cell, String) -> Cell,
        minLen: Int,
        maxDist: Int,
        allowDigits: Boolean
    ): List<Slot> {
        val all = slots.flatMap { it.cells }.map(selector).filter { it.isNotBlank() }
        val counts = all.groupingBy { normalize(it) }.eachCount()
        val raws = HashMap<String, String>()
        all.forEach { raws.getOrPut(normalize(it)) { it } }
        val canon = counts.filter { it.value >= 2 }.keys

        val replace = HashMap<String, String>()
        for ((n, c) in counts) {
            if (c != 1 || n.length < minLen) continue
            if (!allowDigits && n.any { it.isDigit() }) continue
            val best = canon
                .filter { it != n && (allowDigits || it.none { ch -> ch.isDigit() }) && levenshtein(it, n) <= maxDist }
                .minByOrNull { levenshtein(it, n) } ?: continue
            replace[n] = raws.getValue(best)
        }
        if (replace.isEmpty()) return slots
        return slots.map { s ->
            s.copy(cells = s.cells.map { c ->
                val repl = replace[normalize(selector(c))]
                if (repl != null) rebuild(c, repl) else c
            })
        }
    }

    /** Minúsculas, sin acentos, espacios ni signos: "R E C E S O" -> "receso". */
    private fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(MARKS_RE, "")
            .lowercase()
            .filter { it.isLetterOrDigit() }

    private fun median(values: List<Float>): Float {
        val s = values.sorted()
        return s[s.size / 2]
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }
}
