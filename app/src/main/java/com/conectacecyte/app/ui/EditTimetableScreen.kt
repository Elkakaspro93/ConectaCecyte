package com.conectacecyte.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.conectacecyte.app.data.Cell
import com.conectacecyte.app.data.Slot
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.data.parseHHmm
import com.conectacecyte.app.data.toHHmm

/** Editor del horario en forma de tabla (igual que el horario escolar). */
@Composable
fun EditTimetableScreen(
    initial: Timetable,
    onSave: (Timetable) -> Unit,
    onCancel: () -> Unit
) {
    var tt by remember(initial) { mutableStateOf(initial) }
    var cellEdit by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var slotEdit by remember { mutableStateOf<Int?>(null) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconAction(AppIcons.Close, "Cancelar", onCancel)
                Text(
                    "Editar horario",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
                Button(onClick = { onSave(tt) }) { Text("Guardar") }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Toca una celda para editar la materia y el maestro. Toca la hora de una fila para cambiar su horario o marcarla como receso.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tt.group,
                        onValueChange = { tt = tt.copy(group = it) },
                        label = { Text("Grupo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tt.period,
                        onValueChange = { tt = tt.copy(period = it) },
                        label = { Text("Periodo") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Incluir sábado", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = tt.days >= 6, onCheckedChange = { tt = tt.copy(days = if (it) 6 else 5) })
                }

                TimetableGrid(
                    timetable = tt,
                    onCellClick = { slot, dayIdx -> cellEdit = slot to dayIdx },
                    onHourClick = { slot -> slotEdit = slot }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { tt = tt.withNewSlot() }, modifier = Modifier.weight(1f)) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar fila")
                    }
                }
                Spacer(Modifier.size(12.dp))
            }
        }
    }

    cellEdit?.let { (slotIdx, dayIdx) ->
        val slot = tt.slots.getOrNull(slotIdx)
        if (slot == null) {
            cellEdit = null
        } else {
            CellDialog(
                title = "${DayFull[dayIdx]} · ${slot.startMin.toHHmm()}",
                cell = slot.cells.getOrNull(dayIdx) ?: Cell(),
                subjects = tt.subjects(),
                teachers = tt.teachers(),
                teacherFor = { tt.teacherFor(it) },
                onSave = {
                    tt = tt.withCell(slotIdx, dayIdx, it)
                    cellEdit = null
                },
                onDismiss = { cellEdit = null }
            )
        }
    }

    slotEdit?.let { idx ->
        val slot = tt.slots.getOrNull(idx)
        if (slot == null) {
            slotEdit = null
        } else {
            SlotDialog(
                slot = slot,
                onSave = {
                    tt = tt.withSlot(idx, it)
                    slotEdit = null
                },
                onDelete = {
                    tt = tt.withoutSlot(idx)
                    slotEdit = null
                },
                onDismiss = { slotEdit = null }
            )
        }
    }
}

@Composable
private fun CellDialog(
    title: String,
    cell: Cell,
    subjects: List<String>,
    teachers: List<String>,
    teacherFor: (String) -> String,
    onSave: (Cell) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf(cell.subject) }
    var teacher by remember { mutableStateOf(cell.teacher) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Materia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subjects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { s ->
                            PillChip(s, selected = subject.equals(s, ignoreCase = true), onClick = {
                                subject = s
                                if (teacher.isBlank()) teacher = teacherFor(s)
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Maestro(a)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (teachers.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(teachers) { t ->
                            PillChip(t, selected = teacher.equals(t, ignoreCase = true), onClick = { teacher = t })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(Cell(subject.trim(), teacher.trim())) }) { Text("Aceptar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(Cell()) }) {
                    Text("Vaciar", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}

@Composable
private fun SlotDialog(
    slot: Slot,
    onSave: (Slot) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var start by remember { mutableStateOf(slot.startMin.toHHmm()) }
    var end by remember { mutableStateOf(slot.endMin.toHHmm()) }
    var isBreak by remember { mutableStateOf(slot.isBreak) }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Horario de la fila") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it; invalid = false },
                        label = { Text("Inicio (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it; invalid = false },
                        label = { Text("Fin (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Es receso", modifier = Modifier.weight(1f))
                    Switch(checked = isBreak, onCheckedChange = { isBreak = it })
                }
                if (invalid) {
                    Text(
                        "Usa el formato HH:mm y que el fin sea después del inicio.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = onDelete) {
                    Text("Eliminar fila", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = parseHHmm(start)
                val e = parseHHmm(end)
                if (s == null || e == null || e <= s) invalid = true
                else onSave(slot.copy(startMin = s, endMin = e, isBreak = isBreak))
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
