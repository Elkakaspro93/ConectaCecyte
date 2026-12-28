package com.conectacecyte.app.data

import java.util.UUID

/** Número máximo de columnas de días (lunes … sábado). */
const val MAX_DAYS = 6

/** Contenido de una celda de la tabla del horario. */
data class Cell(val subject: String = "", val teacher: String = "") {
    val isEmpty: Boolean get() = subject.isBlank()
}

/** Una fila de la tabla: un rango de horas y una celda por día (índice 0 = lunes). */
data class Slot(
    val id: String = UUID.randomUUID().toString(),
    val startMin: Int,
    val endMin: Int,
    val isBreak: Boolean = false,
    val cells: List<Cell> = List(MAX_DAYS) { Cell() }
)

/** Clase continua (se calcula uniendo filas seguidas con la misma materia). day: 1 = lunes … 7 = domingo. */
data class ClassBlock(
    val id: String,
    val day: Int,
    val startMin: Int,
    val endMin: Int,
    val subject: String,
    val teacher: String
)

data class Timetable(
    val days: Int = 5,
    val group: String = "",
    val period: String = "",
    val slots: List<Slot> = emptyList()
) {
    val hasClasses: Boolean
        get() = slots.any { s -> !s.isBreak && s.cells.any { !it.isEmpty } }

    fun subjects(): List<String> =
        slots.asSequence()
            .filter { !it.isBreak }
            .flatMap { it.cells.asSequence() }
            .filter { !it.isEmpty }
            .map { it.subject.trim() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()

    fun teachers(): List<String> =
        slots.flatMap { it.cells }
            .map { it.teacher.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    /** Maestro que más se repite para una materia (para autocompletar). */
    fun teacherFor(subject: String): String =
        slots.flatMap { it.cells }
            .filter { it.subject.trim().equals(subject.trim(), ignoreCase = true) && it.teacher.isNotBlank() }
            .groupingBy { it.teacher.trim() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key.orEmpty()

    /** Clases continuas por día, uniendo filas contiguas idénticas. */
    fun blocks(): List<ClassBlock> {
        fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)
        val out = mutableListOf<ClassBlock>()
        for (day in 1..days.coerceIn(1, MAX_DAYS)) {
            var open: ClassBlock? = null
            for (slot in slots) {
                val cell = slot.cells.getOrNull(day - 1)
                if (slot.isBreak || cell == null || cell.isEmpty) {
                    open?.let { out.add(it) }
                    open = null
                    continue
                }
                val o = open
                if (o != null && o.endMin == slot.startMin && same(o.subject, cell.subject) && same(o.teacher, cell.teacher)) {
                    open = o.copy(endMin = slot.endMin)
                } else {
                    o?.let { out.add(it) }
                    open = ClassBlock("$day-${slot.startMin}", day, slot.startMin, slot.endMin, cell.subject.trim(), cell.teacher.trim())
                }
            }
            open?.let { out.add(it) }
        }
        return out
    }

    fun withCell(slotIndex: Int, dayIndex: Int, cell: Cell): Timetable = copy(
        slots = slots.mapIndexed { i, s ->
            if (i != slotIndex) s
            else s.copy(cells = s.cells.mapIndexed { d, c -> if (d == dayIndex) cell else c })
        }
    )

    fun withSlot(index: Int, slot: Slot): Timetable =
        copy(slots = slots.mapIndexed { i, s -> if (i == index) slot else s })

    fun withoutSlot(index: Int): Timetable =
        copy(slots = slots.filterIndexed { i, _ -> i != index })

    fun withNewSlot(): Timetable {
        val last = slots.lastOrNull()
        val start = (last?.endMin ?: (7 * 60)).coerceAtMost(23 * 60)
        val duration = last?.let { (it.endMin - it.startMin).takeIf { d -> d in 1..120 } } ?: 50
        return copy(slots = slots + Slot(startMin = start, endMin = (start + duration).coerceAtMost(24 * 60 - 1)))
    }

    companion object {
        /** Plantilla vacía de 8 filas de 50 min para empezar a mano. */
        fun template(): Timetable {
            val slots = List(8) { i ->
                val start = 7 * 60 + i * 50
                Slot(startMin = start, endMin = start + 50)
            }
            return Timetable(days = 5, slots = slots)
        }
    }
}

enum class Priority(val label: String) { LOW("Baja"), NORMAL("Normal"), HIGH("Alta") }

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: String = "",
    val dueEpochDay: Long? = null,
    val priority: Priority = Priority.NORMAL,
    val done: Boolean = false
)

/** Una calificación de una materia. weight = porcentaje (0–100) que vale en la calificación final. */
data class GradeEntry(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val name: String,
    val score: Double,
    val weight: Double
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** true = colores Material You del fondo de pantalla (Android 12+). */
    val useDynamic: Boolean = true,
    /** Color semilla (ARGB) cuando no se usan los colores dinámicos. */
    val seedColor: Long = 0xFF2A5CAA,
    val passingGrade: Int = 60,
    val showSeconds: Boolean = true,
    /** Aviso al iniciar cada clase, con la clase (o descanso) siguiente. */
    val classNotify: Boolean = false,
    /** Recordatorios de tareas con prioridad alta. */
    val taskNotify: Boolean = false,
    /** Cada cuántas horas recordar si la tarea vence hoy (o ya venció). */
    val intervalToday: Int = 2,
    /** Cada cuántas horas si vence en 1 a 3 días. */
    val intervalSoon: Int = 6,
    /** Cada cuántas horas si vence en más de 3 días o no tiene fecha. */
    val intervalLater: Int = 24,
    /** No enviar recordatorios de tareas en el horario de silencio. */
    val quietEnabled: Boolean = true,
    val quietStartMin: Int = 22 * 60,
    val quietEndMin: Int = 7 * 60
)

fun Int.toHHmm(): String = "%02d:%02d".format(this / 60, this % 60)

private val HHMM = Regex("""^(\d{1,2})[:.](\d{2})$""")

/** "7:05" o "07:05" -> minutos desde las 00:00, o null si no es válido. */
fun parseHHmm(text: String): Int? {
    val m = HHMM.matchEntire(text.trim()) ?: return null
    val h = m.groupValues[1].toInt()
    val min = m.groupValues[2].toInt()
    return if (h in 0..23 && min in 0..59) h * 60 + min else null
}
