package com.conectacecyte.app.data

import java.time.LocalDateTime

/** Elemento del día: una clase o un descanso (receso) entre clases. */
sealed interface DayItem {
    val startMin: Int
    val endMin: Int

    data class Class(val block: ClassBlock) : DayItem {
        override val startMin: Int get() = block.startMin
        override val endMin: Int get() = block.endMin
    }

    data class Break(override val startMin: Int, override val endMin: Int) : DayItem
}

/**
 * Clases y descansos de un día, ordenados. Un receso solo cuenta si ese día hay clases antes
 * y después (así "Descanso" aparece únicamente cuando de verdad aplica).
 */
fun dayItems(tt: Timetable, day: Int): List<DayItem> {
    val blocks = tt.blocks().filter { it.day == day }.sortedBy { it.startMin }
    if (blocks.isEmpty()) return emptyList()
    val all = ArrayList<DayItem>()
    blocks.forEach { all.add(DayItem.Class(it)) }
    tt.slots
        .filter { slot ->
            slot.isBreak &&
                blocks.any { it.endMin <= slot.startMin } &&
                blocks.any { it.startMin >= slot.endMin }
        }
        .forEach { all.add(DayItem.Break(it.startMin, it.endMin)) }
    return all.sortedBy { it.startMin }
}

/** Lo que sigue inmediatamente después de [block] (otra clase, un descanso o nada). */
fun itemAfter(tt: Timetable, block: ClassBlock): DayItem? =
    dayItems(tt, block.day).firstOrNull { it.startMin >= block.endMin }

data class ClassStatus(
    val current: ClassBlock?,
    /** Receso en curso (si ahora es hora de descanso). */
    val currentBreak: DayItem.Break?,
    /** Lo siguiente de hoy: clase o descanso. */
    val next: DayItem?,
    val items: List<DayItem>,
    /** Primera clase del siguiente día con clases: (días de diferencia, clase). */
    val nextDay: Pair<Int, ClassBlock>?
)

/** Calcula qué hay ahora y qué sigue (incluyendo el descanso) para el momento [now]. */
fun statusAt(tt: Timetable, now: LocalDateTime): ClassStatus {
    val day = now.dayOfWeek.value
    val minutes = now.hour * 60 + now.minute
    val items = dayItems(tt, day)
    val current = items.filterIsInstance<DayItem.Class>()
        .map { it.block }
        .firstOrNull { minutes >= it.startMin && minutes < it.endMin }
    val currentBreak = items.filterIsInstance<DayItem.Break>()
        .firstOrNull { minutes >= it.startMin && minutes < it.endMin }
    val next = items.firstOrNull { it.startMin > minutes }
    val nextDay = if (next == null) {
        val blocks = tt.blocks()
        (1..7).firstNotNullOfOrNull { off ->
            val d = (day - 1 + off) % 7 + 1
            blocks.filter { it.day == d }.minByOrNull { it.startMin }?.let { off to it }
        }
    } else null
    return ClassStatus(current, currentBreak, next, items, nextDay)
}

/** Próxima clase que empieza después de [now] (hasta una semana adelante) y su hora de inicio. */
fun nextClassStart(tt: Timetable, now: LocalDateTime): Pair<LocalDateTime, ClassBlock>? {
    val blocks = tt.blocks()
    for (off in 0..7) {
        val date = now.toLocalDate().plusDays(off.toLong())
        val day = date.dayOfWeek.value
        for (b in blocks.filter { it.day == day }.sortedBy { it.startMin }) {
            val dt = date.atTime(b.startMin / 60, b.startMin % 60)
            if (dt.isAfter(now)) return dt to b
        }
    }
    return null
}
