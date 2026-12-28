package com.conectacecyte.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.conectacecyte.app.data.AppRepository
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.Priority
import com.conectacecyte.app.data.TaskItem
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.data.nextClassStart
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Programa las alarmas del sistema:
 *  - una alarma para el inicio de la próxima clase (exacta si el usuario permite "Alarmas y recordatorios");
 *  - una alarma para el próximo recordatorio de tareas de prioridad alta (según los intervalos elegidos).
 * Cada alarma, al dispararse, publica su notificación y vuelve a llamar a [rescheduleAll].
 */
object ReminderScheduler {
    private const val REQ_CLASS = 41
    private const val REQ_TASKS = 42
    const val EXTRA_BLOCK_ID = "block_id"
    const val EXTRA_AT = "at"

    fun canExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    suspend fun rescheduleAll(context: Context) {
        val app = context.applicationContext
        val repo = AppRepository(app)
        val settings = repo.settings.first()
        val timetable = repo.timetable.first()
        val tasks = repo.tasks.first()
        scheduleClass(app, settings, timetable)
        scheduleTasks(app, repo, settings, tasks)
    }

    // ------------------------------------------------------------------ clases

    private fun scheduleClass(ctx: Context, s: AppSettings, tt: Timetable) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        // +45 s: evita volver a programar la misma clase si la alarma llegó unos segundos antes
        val next = if (s.classNotify) nextClassStart(tt, LocalDateTime.now().plusSeconds(45)) else null
        if (next == null) {
            cancel(ctx, am, REQ_CLASS, ClassAlarmReceiver::class.java)
            return
        }
        val (dt, block) = next
        val at = dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(ctx, ClassAlarmReceiver::class.java)
            .putExtra(EXTRA_BLOCK_ID, block.id)
            .putExtra(EXTRA_AT, at)
        val pi = PendingIntent.getBroadcast(
            ctx, REQ_CLASS, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(am, at, pi, exact = true)
    }

    // ------------------------------------------------------------------ tareas

    private suspend fun scheduleTasks(ctx: Context, repo: AppRepository, s: AppSettings, tasks: List<TaskItem>) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val high = tasks.filter { !it.done && it.priority == Priority.HIGH }
        if (!s.taskNotify || high.isEmpty()) {
            cancel(ctx, am, REQ_TASKS, TaskAlarmReceiver::class.java)
            return
        }

        val now = System.currentTimeMillis()
        // Tareas nuevas: el primer aviso llega un intervalo después de crearlas/activar el aviso.
        val old = repo.reminderLast.first()
        val last = high.associate { it.id to (old[it.id] ?: now) }
        if (last != old) repo.setReminderLast(last)

        val today = LocalDate.now()
        var candidate = high.minOf { t ->
            last.getValue(t.id) + TaskReminders.intervalHoursFor(t, s, today) * 3_600_000L
        }
        candidate = maxOf(candidate, now + 60_000L)
        candidate = TaskReminders.adjustForQuiet(s, candidate)
        // Re-evalúa cada medianoche: al acercarse la fecha de entrega el intervalo se acorta.
        val midnight = today.plusDays(1).atTime(0, 1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val pi = PendingIntent.getBroadcast(
            ctx, REQ_TASKS, Intent(ctx, TaskAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(am, minOf(candidate, midnight), pi, exact = false)
    }

    // ------------------------------------------------------------------ utilidades

    private fun setAlarm(am: AlarmManager, at: Long, pi: PendingIntent, exact: Boolean) {
        try {
            if (exact && (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms())) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun cancel(ctx: Context, am: AlarmManager, request: Int, receiver: Class<*>) {
        val pi = PendingIntent.getBroadcast(
            ctx, request, Intent(ctx, receiver),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }
}
