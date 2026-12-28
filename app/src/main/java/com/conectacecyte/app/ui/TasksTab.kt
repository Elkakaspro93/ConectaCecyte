package com.conectacecyte.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.MainViewModel
import com.conectacecyte.app.data.Priority
import com.conectacecyte.app.data.TaskItem
import java.time.LocalDate

@Composable
fun TasksTab(vm: MainViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val timetable by vm.timetable.collectAsStateWithLifecycle()
    var showDone by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskItem?>(null) }
    var creating by remember { mutableStateOf(false) }

    val pending = tasks.filter { !it.done }
    val done = tasks.filter { it.done }
    val today = LocalDate.now().toEpochDay()

    fun bucket(t: TaskItem): Int {
        val d = t.dueEpochDay ?: return 4
        return when {
            d < today -> 0
            d == today -> 1
            d <= today + 7 -> 2
            else -> 3
        }
    }

    val sections: List<Pair<String, List<TaskItem>>> = if (showDone) {
        if (done.isEmpty()) emptyList() else listOf("Completadas" to done)
    } else {
        val titles = listOf("Vencidas", "Hoy", "Esta semana", "Más adelante", "Sin fecha")
        pending
            .sortedWith(compareBy<TaskItem> { it.dueEpochDay ?: Long.MAX_VALUE }.thenByDescending { it.priority.ordinal })
            .groupBy { bucket(it) }
            .toSortedMap()
            .map { (b, list) -> titles[b] to list }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("Pendientes (${pending.size})", selected = !showDone, onClick = { showDone = false })
                    PillChip("Completadas (${done.size})", selected = showDone, onClick = { showDone = true })
                }
            }
            if (sections.isEmpty()) {
                item {
                    AppCard {
                        EmptyState(
                            icon = AppIcons.Tasks,
                            title = if (showDone) "Nada completado aún" else "Todo al día",
                            message = if (showDone) "Las tareas que marques como hechas aparecerán aquí."
                            else "Agrega tareas con fecha de entrega para no olvidarlas."
                        )
                    }
                }
            }
            sections.forEach { (title, list) ->
                item(key = "h-$title") {
                    SectionTitle(
                        title,
                        trailing = {
                            Text(
                                list.size.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (title == "Vencidas") MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
                items(list, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onToggle = { vm.toggleTask(task.id) },
                        onClick = { editing = task }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(AppIcons.Add, contentDescription = null) },
            text = { Text("Nueva tarea") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    if (creating) {
        TaskDialog(
            initial = null,
            subjects = timetable.subjects(),
            onSave = {
                vm.saveTask(it)
                creating = false
            },
            onDelete = null,
            onDismiss = { creating = false }
        )
    }
    editing?.let { task ->
        TaskDialog(
            initial = task,
            subjects = timetable.subjects(),
            onSave = {
                vm.saveTask(it)
                editing = null
            },
            onDelete = {
                vm.deleteTask(task.id)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun TaskCard(task: TaskItem, onToggle: () -> Unit, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AppCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .then(
                            if (task.done) Modifier.background(scheme.primary)
                            else Modifier.border(2.dp, scheme.outline, CircleShape)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.done) {
                        Icon(AppIcons.Check, contentDescription = "Completada", tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    color = if (task.done) scheme.onSurfaceVariant else scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (task.subject.isNotBlank()) {
                        Text(task.subject, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    }
                    task.dueEpochDay?.let { due ->
                        val (label, kind) = dueInfo(due)
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                task.done -> scheme.onSurfaceVariant
                                kind == DueKind.OVERDUE -> scheme.error
                                kind == DueKind.TODAY -> scheme.primary
                                else -> scheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            if (!task.done && task.priority != Priority.NORMAL) {
                Icon(
                    AppIcons.Flag,
                    contentDescription = "Prioridad ${task.priority.label}",
                    tint = if (task.priority == Priority.HIGH) scheme.error else scheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskDialog(
    initial: TaskItem?,
    subjects: List<String>,
    onSave: (TaskItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subject by remember { mutableStateOf(initial?.subject.orEmpty()) }
    var due by remember { mutableStateOf(initial?.dueEpochDay) }
    var priority by remember { mutableStateOf(initial?.priority ?: Priority.NORMAL) }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nueva tarea" else "Editar tarea") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Materia (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subjects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { s ->
                            PillChip(s, selected = subject.equals(s, ignoreCase = true), onClick = { subject = s })
                        }
                    }
                }

                Text("Fecha de entrega", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(
                        due?.let { dueInfo(it).first } ?: "Elegir fecha",
                        selected = due != null,
                        onClick = { showPicker = true }
                    )
                    PillChip("Mañana", selected = false, onClick = { due = LocalDate.now().toEpochDay() + 1 })
                    if (due != null) PillChip("Quitar", selected = false, onClick = { due = null })
                }

                Text("Prioridad", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { p ->
                        PillChip(p.label, selected = priority == p, onClick = { priority = p })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val base = initial ?: TaskItem(title = "")
                    onSave(base.copy(title = title.trim(), subject = subject.trim(), dueEpochDay = due, priority = priority))
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (due ?: LocalDate.now().toEpochDay()) * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = Math.floorDiv(it, 86_400_000L) }
                    showPicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = state)
        }
    }
}
