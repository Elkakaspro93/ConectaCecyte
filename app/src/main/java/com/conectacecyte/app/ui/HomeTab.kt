package com.conectacecyte.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.MainViewModel
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.ClassBlock
import com.conectacecyte.app.data.ClassStatus
import com.conectacecyte.app.data.DayItem
import com.conectacecyte.app.data.TaskItem
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.data.statusAt
import com.conectacecyte.app.data.toHHmm
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val DateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", EsLocale)

@Composable
fun HomeTab(
    vm: MainViewModel,
    settings: AppSettings,
    onScan: () -> Unit,
    onOpenTasks: () -> Unit
) {
    val timetable by vm.timetable.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }
    val status = remember(timetable, now.dayOfWeek, now.hour, now.minute) { statusAt(timetable, now) }
    val upcoming = remember(tasks) {
        tasks.filter { !it.done }
            .sortedWith(compareBy<TaskItem> { it.dueEpochDay ?: Long.MAX_VALUE }.thenByDescending { it.priority.ordinal })
            .take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ClockHero(now, settings.showSeconds, timetable) }

        if (!timetable.hasClasses) {
            item {
                AppCard {
                    EmptyState(
                        icon = AppIcons.Calendar,
                        title = "Agrega tu horario",
                        message = "Escanea una foto o captura de tu horario y la app leerá las horas y materias por ti."
                    ) {
                        Button(onClick = onScan) {
                            Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Escanear horario")
                        }
                    }
                }
            }
        } else {
            item { NowCard(minutesOfDay = now.hour * 60 + now.minute, seconds = now.second, status = status) }
            item { NextCard(minutesOfDay = now.hour * 60 + now.minute, status = status) }
            if (status.items.isNotEmpty()) {
                item { SectionTitle("Clases de hoy") }
                item { TodayList(status = status, minutesOfDay = now.hour * 60 + now.minute) }
            }
        }

        item {
            SectionTitle("Próximas entregas") {
                TextButton(onClick = onOpenTasks) { Text("Ver todas") }
            }
        }
        if (upcoming.isEmpty()) {
            item {
                AppCard {
                    Text(
                        "Sin entregas pendientes. ¡Buen trabajo!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                AppCard {
                    upcoming.forEachIndexed { i, task ->
                        MiniTaskRow(task, onClick = onOpenTasks)
                        if (i < upcoming.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockHero(now: LocalDateTime, showSeconds: Boolean, timetable: Timetable) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                now.format(DateFmt).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("HH:mm")),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1).sp,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (showSeconds) {
                    Text(
                        now.format(DateTimeFormatter.ofPattern(":ss")),
                        fontSize = 22.sp,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
                    )
                }
            }
        }
        if (timetable.group.isNotBlank()) {
            Box(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    "Grupo ${timetable.group}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NowCard(minutesOfDay: Int, seconds: Int, status: ClassStatus) {
    val scheme = MaterialTheme.colorScheme
    val current = status.current
    val brk = status.currentBreak

    val container = when {
        current != null -> scheme.primaryContainer
        brk != null -> scheme.tertiaryContainer
        else -> scheme.surfaceContainerLow
    }
    val onContainer = when {
        current != null -> scheme.onPrimaryContainer
        brk != null -> scheme.onTertiaryContainer
        else -> scheme.onSurface
    }
    val accent = if (brk != null) scheme.tertiary else scheme.primary
    val muted = if (current != null || brk != null) onContainer.copy(alpha = 0.75f) else scheme.onSurfaceVariant

    val startMin = current?.startMin ?: brk?.startMin
    val endMin = current?.endMin ?: brk?.endMin

    AppCard(container = container) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                when {
                    current != null -> "EN CLASE AHORA"
                    brk != null -> "DESCANSO"
                    else -> "SIN CLASE"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (current != null || brk != null) accent else scheme.onSurfaceVariant
            )
            Text(
                when {
                    current != null -> current.subject
                    brk != null -> "Descanso"
                    else -> "Nada por ahora"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = onContainer
            )

            if (current != null) {
                val details = listOf(current.teacher, "${current.startMin.toHHmm()} – ${current.endMin.toHHmm()}")
                    .filter { it.isNotBlank() }
                    .joinToString("  ·  ")
                Text(details, style = MaterialTheme.typography.bodyMedium, color = muted)
            } else if (brk != null) {
                Text(
                    "${brk.startMin.toHHmm()} – ${brk.endMin.toHHmm()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted
                )
                (status.next as? DayItem.Class)?.let { n ->
                    Text(
                        "Después: ${n.block.subject} a las ${n.startMin.toHHmm()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted
                    )
                }
            }

            if (startMin != null && endMin != null) {
                val total = ((endMin - startMin) * 60).coerceAtLeast(1)
                val elapsed = (minutesOfDay * 60 + seconds - startMin * 60).coerceIn(0, total)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { elapsed.toFloat() / total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.18f)
                )
                Text(
                    "Termina en ${formatMinutes(endMin - minutesOfDay)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted
                )
            }
        }
    }
}

/** "Siguiente": la próxima clase o, si lo que sigue es el receso, "Descanso". */
@Composable
private fun NextCard(minutesOfDay: Int, status: ClassStatus) {
    val scheme = MaterialTheme.colorScheme
    val next = status.next
    AppCard {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(if (next is DayItem.Break) AppIcons.Break else AppIcons.Schedule)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Siguiente", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                when (next) {
                    is DayItem.Class -> {
                        Text(
                            next.block.subject,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (next.block.teacher.isNotBlank()) {
                            Text(next.block.teacher, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                    is DayItem.Break -> {
                        Text("Descanso", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${next.endMin - next.startMin} min · hasta las ${next.endMin.toHHmm()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    null -> {
                        Text("Sin más clases hoy", style = MaterialTheme.typography.titleMedium)
                        status.nextDay?.let { (offset, block) ->
                            val label = if (offset == 1) "Mañana" else DayFull[block.day - 1]
                            Text(
                                "$label · ${block.startMin.toHHmm()} · ${block.subject}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (next != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(next.startMin.toHHmm(), style = MaterialTheme.typography.titleMedium, color = scheme.primary)
                    Text(
                        "en ${formatMinutes(next.startMin - minutesOfDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Lista del día con clases y descansos. */
@Composable
private fun TodayList(status: ClassStatus, minutesOfDay: Int) {
    val scheme = MaterialTheme.colorScheme
    AppCard {
        status.items.forEachIndexed { i, item ->
            val past = item.endMin <= minutesOfDay
            val isCurrent = when (item) {
                is DayItem.Class -> item.block.id == status.current?.id
                is DayItem.Break -> item == status.currentBreak
            }
            val titleColor = if (past) scheme.onSurfaceVariant.copy(alpha = 0.6f) else scheme.onSurface
            val subColor = scheme.onSurfaceVariant.copy(alpha = if (past) 0.5f else 0.9f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isCurrent && item is DayItem.Break -> scheme.tertiaryContainer.copy(alpha = 0.45f)
                            isCurrent -> scheme.primaryContainer.copy(alpha = 0.45f)
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        }
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.width(58.dp)) {
                    Text(item.startMin.toHHmm(), style = MaterialTheme.typography.labelLarge, color = titleColor)
                    Text(item.endMin.toHHmm(), style = MaterialTheme.typography.bodySmall, color = subColor)
                }
                when (item) {
                    is DayItem.Class -> Column(Modifier.weight(1f)) {
                        Text(
                            item.block.subject,
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.block.teacher.isNotBlank()) {
                            Text(item.block.teacher, style = MaterialTheme.typography.bodySmall, color = subColor)
                        }
                    }
                    is DayItem.Break -> Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            AppIcons.Break,
                            contentDescription = null,
                            tint = if (past) subColor else scheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Descanso", style = MaterialTheme.typography.titleSmall, color = titleColor)
                    }
                }
                if (isCurrent) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (item is DayItem.Break) scheme.tertiary else scheme.primary)
                    )
                }
            }
            if (i < status.items.lastIndex) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun MiniTaskRow(task: TaskItem, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (task.subject.isNotBlank()) {
                Text(task.subject, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
        task.dueEpochDay?.let { due ->
            val (label, kind) = dueInfo(due)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = when (kind) {
                    DueKind.OVERDUE -> scheme.error
                    DueKind.TODAY -> scheme.primary
                    else -> scheme.onSurfaceVariant
                }
            )
        }
    }
}
