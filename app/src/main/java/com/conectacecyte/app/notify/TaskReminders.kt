package com.conectacecyte.app.notify

import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Reglas puras de los recordatorios de tareas (fáciles de probar). */
object TaskReminders {

    /**
     * Cada cuántas horas recordar una tarea según qué tan cerca está su entrega:
     * hoy o vencida -> intervalToday; en 1 a 3 días -> intervalSoon; más lejos o sin fecha -> intervalLater.
     */
    fun intervalHoursFor(task: TaskItem, s: AppSettings, today: LocalDate): Int {
        val due = task.dueEpochDay ?: return s.intervalLater
        val diff = due - today.toEpochDay()
        return when {
            diff <= 0L -> s.intervalToday
            diff <= 3L -> s.intervalSoon
            else -> s.intervalLater
        }
    }

    fun isQuiet(s: AppSettings, minuteOfDay: Int): Boolean {
        if (!s.quietEnabled) return false
        val a = s.quietStartMin
        val b = s.quietEndMin
        return when {
            a == b -> false
            a < b -> minuteOfDay in a until b
            else -> minuteOfDay >= a || minuteOfDay < b
        }
    }

    /** Si [millis] cae en el horario de silencio, lo mueve al final de ese horario. */
    fun adjustForQuiet(s: AppSettings, millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        if (!s.quietEnabled || s.quietStartMin == s.quietEndMin) return millis
        val dt = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
        val minute = dt.hour * 60 + dt.minute
        if (!isQuiet(s, minute)) return millis
        val endH = s.quietEndMin / 60
        val endM = s.quietEndMin % 60
        val date = if (s.quietStartMin < s.quietEndMin || minute < s.quietEndMin) dt.toLocalDate() else dt.toLocalDate().plusDays(1)
        return date.atTime(endH, endM).atZone(zone).toInstant().toEpochMilli()
    }
}
