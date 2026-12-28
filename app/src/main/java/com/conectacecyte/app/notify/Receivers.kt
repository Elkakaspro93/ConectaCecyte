package com.conectacecyte.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.conectacecyte.app.data.AppRepository
import com.conectacecyte.app.data.Priority
import com.conectacecyte.app.data.itemAfter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Base: ejecuta el trabajo en una corrutina sin que el sistema mate el receiver. */
abstract class AsyncReceiver : BroadcastReceiver() {
    abstract suspend fun handle(context: Context, intent: Intent)

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                handle(app, intent)
            } catch (e: Exception) {
                // un fallo de aviso no debe tumbar la app
            } finally {
                pending.finish()
            }
        }
    }
}

/** Se dispara al iniciar una clase: avisa cuál es la siguiente (o el descanso). */
class ClassAlarmReceiver : AsyncReceiver() {
    override suspend fun handle(context: Context, intent: Intent) {
        val repo = AppRepository(context)
        val settings = repo.settings.first()
        val blockId = intent.getStringExtra(ReminderScheduler.EXTRA_BLOCK_ID)
        val at = intent.getLongExtra(ReminderScheduler.EXTRA_AT, 0L)

        if (settings.classNotify && blockId != null) {
            val timetable = repo.timetable.first()
            val block = timetable.blocks().firstOrNull { it.id == blockId }
            val lateMs = System.currentTimeMillis() - at
            // Si el teléfono retrasó la alarma más de 15 min, el aviso ya no sirve
            if (block != null && lateMs < 15 * 60_000L) {
                Notifier.postClassStart(context, block, itemAfter(timetable, block))
            }
        }
        ReminderScheduler.rescheduleAll(context)
    }
}

/** Se dispara según los intervalos elegidos: recuerda las tareas de prioridad alta que toca. */
class TaskAlarmReceiver : AsyncReceiver() {
    override suspend fun handle(context: Context, intent: Intent) {
        val repo = AppRepository(context)
        val settings = repo.settings.first()

        if (settings.taskNotify) {
            val high = repo.tasks.first().filter { !it.done && it.priority == Priority.HIGH }
            val now = System.currentTimeMillis()
            val zdt = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
            val minute = zdt.hour * 60 + zdt.minute

            if (high.isNotEmpty() && !TaskReminders.isQuiet(settings, minute)) {
                val last = repo.reminderLast.first()
                val today = LocalDate.now()
                val due = high.filter { t ->
                    val l = last[t.id] ?: return@filter false
                    now + 60_000L >= l + TaskReminders.intervalHoursFor(t, settings, today) * 3_600_000L
                }
                if (due.isNotEmpty()) {
                    val ordered = due.sortedWith(compareBy({ it.dueEpochDay ?: Long.MAX_VALUE }, { it.title }))
                    Notifier.postTaskReminder(context, ordered)
                    repo.setReminderLast(last + due.associate { it.id to now })
                }
            }
        }
        ReminderScheduler.rescheduleAll(context)
    }
}

/** Reinicio, cambio de hora/zona o actualización de la app: vuelve a programar las alarmas. */
class BootReceiver : AsyncReceiver() {
    override suspend fun handle(context: Context, intent: Intent) {
        ReminderScheduler.rescheduleAll(context)
    }
}
