package com.conectacecyte.app.notify

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.conectacecyte.app.MainActivity
import com.conectacecyte.app.R
import com.conectacecyte.app.data.ClassBlock
import com.conectacecyte.app.data.DayItem
import com.conectacecyte.app.data.TaskItem
import com.conectacecyte.app.data.toHHmm
import com.conectacecyte.app.ui.dueInfo

/** Crea los canales y publica las notificaciones de la app. */
object Notifier {
    const val CHANNEL_CLASSES = "classes"
    const val CHANNEL_TASKS = "tasks"
    const val EXTRA_TAB = "tab"
    private const val ID_CLASS = 1001
    private const val ID_TASKS = 2001
    private const val ID_TEST = 3001

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CLASSES, "Clases", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso al iniciar cada clase con la clase siguiente"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TASKS, "Tareas urgentes", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Recordatorios de tareas con prioridad alta"
            }
        )
    }

    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun openApp(context: Context, tab: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TAB, tab)
        }
        return PendingIntent.getActivity(
            context, tab, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun nextLine(next: DayItem?): String = when (next) {
        is DayItem.Class -> "Siguiente: ${next.block.subject} a las ${next.startMin.toHHmm()}"
        is DayItem.Break -> "Siguiente: Descanso a las ${next.startMin.toHHmm()} (${next.endMin - next.startMin} min)"
        null -> "Es tu última clase de hoy"
    }

    /** "Empieza X" + qué sigue (otra clase, el descanso o fin del día). */
    @SuppressLint("MissingPermission")
    fun postClassStart(context: Context, block: ClassBlock, next: DayItem?) {
        if (!canPost(context)) return
        ensureChannels(context)
        val detail = listOf(block.teacher, "${block.startMin.toHHmm()} – ${block.endMin.toHHmm()}")
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val line = nextLine(next)
        val n = NotificationCompat.Builder(context, CHANNEL_CLASSES)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Empieza ${block.subject}")
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$detail\n$line"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 0))
            .build()
        NotificationManagerCompat.from(context).notify(ID_CLASS, n)
    }

    /** Resumen de tareas de prioridad alta que toca recordar. */
    @SuppressLint("MissingPermission")
    fun postTaskReminder(context: Context, tasks: List<TaskItem>) {
        if (tasks.isEmpty() || !canPost(context)) return
        ensureChannels(context)
        val lines = tasks.take(6).map { t ->
            buildString {
                append("• ").append(t.title)
                if (t.subject.isNotBlank()) append(" (").append(t.subject).append(")")
                t.dueEpochDay?.let { append(" — ").append(dueInfo(it).first) }
            }
        }
        val title = if (tasks.size == 1) "Tarea urgente" else "${tasks.size} tareas urgentes"
        val style = NotificationCompat.InboxStyle().also { st ->
            lines.forEach { st.addLine(it) }
            st.setSummaryText("Prioridad alta")
        }
        val n = NotificationCompat.Builder(context, CHANNEL_TASKS)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 2))
            .build()
        NotificationManagerCompat.from(context).notify(ID_TASKS, n)
    }

    @SuppressLint("MissingPermission")
    fun postTest(context: Context): Boolean {
        if (!canPost(context)) return false
        ensureChannels(context)
        val n = NotificationCompat.Builder(context, CHANNEL_CLASSES)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Notificaciones activadas")
            .setContentText("Así te avisaremos de tus clases y tareas.")
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 0))
            .build()
        NotificationManagerCompat.from(context).notify(ID_TEST, n)
        return true
    }
}
