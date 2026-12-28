package com.conectacecyte.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.MainViewModel
import com.conectacecyte.app.PomoMode
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.GradeEntry
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ToolsTab(vm: MainViewModel, settings: AppSettings) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = page != 0) { page = 0 }
    when (page) {
        1 -> GradesPage(vm, settings, onBack = { page = 0 })
        2 -> PomodoroPage(vm, onBack = { page = 0 })
        3 -> AbsencesPage(vm, onBack = { page = 0 })
        else -> ToolsMenu(onOpen = { page = it })
    }
}

@Composable
private fun ToolsMenu(onOpen: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolCard(AppIcons.Calculate, "Calificaciones", "Promedio por materia y cuánto necesitas para aprobar") { onOpen(1) } }
        item { ToolCard(AppIcons.Timer, "Temporizador de estudio", "Sesiones de enfoque de 25 min con descansos (Pomodoro)") { onOpen(2) } }
        item { ToolCard(AppIcons.School, "Control de faltas", "Cuenta tus inasistencias por materia") { onOpen(3) } }
    }
}

@Composable
private fun ToolCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    AppCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon, size = 52)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SubPageHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconAction(AppIcons.Back, "Volver", onBack)
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
    }
}

private fun fmtNum(d: Double): String =
    if (abs(d - d.roundToInt()) < 0.05) d.roundToInt().toString() else "%.1f".format(Locale.US, d)

// ---------------------------------------------------------------- Calificaciones

@Composable
private fun GradesPage(vm: MainViewModel, settings: AppSettings, onBack: () -> Unit) {
    val timetable by vm.timetable.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val subjects = remember(timetable, grades) {
        (timetable.subjects() + grades.map { it.subject })
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }
    var selected by rememberSaveable { mutableStateOf("") }
    val current = subjects.firstOrNull { it == selected } ?: subjects.firstOrNull().orEmpty()
    var showDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        SubPageHeader("Calificaciones", onBack)
        if (subjects.isEmpty()) {
            AppCardPadded {
                EmptyState(
                    icon = AppIcons.Calculate,
                    title = "Sin materias",
                    message = "Agrega tu horario para elegir materias y registrar calificaciones."
                )
            }
        } else {
            val entries = grades.filter { it.subject.equals(current, ignoreCase = true) }
            val weightDone = entries.sumOf { it.weight }
            val points = entries.sumOf { it.score * it.weight / 100.0 }
            val remaining = 100.0 - weightDone
            val pass = settings.passingGrade

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { s -> PillChip(s, selected = s == current, onClick = { selected = s }) }
                    }
                }
                item {
                    AppCard {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("PROMEDIO DE ${current.uppercase()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val avg = if (weightDone > 0) points / (weightDone / 100.0) else null
                            Text(
                                avg?.let { fmtNum(it) } ?: "—",
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Light,
                                color = when {
                                    avg == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    avg >= pass -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.error
                                }
                            )
                            Text(
                                gradeMessage(entries.isEmpty(), points, remaining, pass),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(entries, key = { it.id }) { e ->
                    AppCard {
                        Row(
                            modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name.ifBlank { "Evaluación" }, style = MaterialTheme.typography.titleSmall)
                                Text("Vale ${fmtNum(e.weight)} %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(fmtNum(e.score), style = MaterialTheme.typography.titleLarge)
                            IconAction(AppIcons.Delete, "Eliminar", { vm.deleteGrade(e.id) })
                        }
                    }
                }
                item {
                    Button(onClick = { showDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Agregar calificación")
                    }
                }
            }
        }
    }

    if (showDialog && current.isNotEmpty()) {
        GradeDialog(
            subject = current,
            onSave = {
                vm.addGrade(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

private fun gradeMessage(empty: Boolean, points: Double, remaining: Double, pass: Int): String = when {
    empty -> "Agrega tus calificaciones y el porcentaje que vale cada una."
    remaining <= 0.01 ->
        if (points >= pass) "Calificación final: ${fmtNum(points)}. ¡Aprobada!" else "Calificación final: ${fmtNum(points)}. No alcanza el mínimo de $pass."
    else -> {
        val need = (pass - points) / (remaining / 100.0)
        when {
            need <= 0 -> "Ya aseguraste el mínimo aprobatorio ($pass)."
            need > 100 -> "Aunque saques 100 en lo que falta, ya no alcanzas $pass."
            else -> "Necesitas ${fmtNum(need)} en el ${fmtNum(remaining)} % restante para aprobar con $pass."
        }
    }
}

@Composable
private fun GradeDialog(subject: String, onSave: (GradeEntry) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    val s = score.replace(',', '.').toDoubleOrNull()
    val w = weight.replace(',', '.').toDoubleOrNull()
    val valid = s != null && w != null && s in 0.0..100.0 && w > 0.0 && w <= 100.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva calificación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subject, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text("Nombre (Parcial 1, Examen…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    score, { score = it }, label = { Text("Calificación (0–100)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    weight, { weight = it }, label = { Text("Porcentaje que vale (%)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(GradeEntry(subject = subject, name = name.trim(), score = s!!, weight = w!!))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun AppCardPadded(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = 20.dp)) { AppCard { content() } }
}

// ---------------------------------------------------------------- Pomodoro

@Composable
private fun PomodoroPage(vm: MainViewModel, onBack: () -> Unit) {
    val pomo by vm.pomo.collectAsStateWithLifecycle()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(pomo.running) {
        while (pomo.running) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= pomo.endAtMs) {
                vm.pomoFinish()
                break
            }
            delay(250)
        }
    }

    val remaining = if (pomo.running) (pomo.endAtMs - nowMs).coerceAtLeast(0L) else pomo.remainingMs
    val total = pomo.mode.minutes * 60_000L
    val progress = 1f - (remaining.toFloat() / total).coerceIn(0f, 1f)
    val totalSec = ((remaining + 999) / 1000).toInt()
    val clock = "%02d:%02d".format(totalSec / 60, totalSec % 60)

    Column(Modifier.fillMaxSize()) {
        SubPageHeader("Temporizador de estudio", onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PomoMode.entries.forEach { m ->
                    PillChip("${m.label} ${m.minutes}'", selected = pomo.mode == m, onClick = { vm.pomoSetMode(m) })
                }
            }
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.size(250.dp),
                    strokeWidth = 12.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(250.dp),
                    strokeWidth = 12.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = androidx.compose.ui.graphics.Color.Transparent
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(clock, fontSize = 56.sp, fontWeight = FontWeight.Light, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
                    Text(pomo.mode.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (pomo.justFinished) {
                Text("¡Sesión terminada! Sigue el siguiente paso.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = vm::pomoReset) {
                    Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reiniciar")
                }
                Button(onClick = vm::pomoToggle) {
                    Icon(if (pomo.running) AppIcons.Pause else AppIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pomo.running) "Pausar" else "Iniciar")
                }
            }
            Text(
                "Sesiones de enfoque completadas: ${pomo.sessions}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------- Faltas

@Composable
private fun AbsencesPage(vm: MainViewModel, onBack: () -> Unit) {
    val timetable by vm.timetable.collectAsStateWithLifecycle()
    val absences by vm.absences.collectAsStateWithLifecycle()
    val subjects = remember(timetable) { timetable.subjects() }

    Column(Modifier.fillMaxSize()) {
        SubPageHeader("Control de faltas", onBack)
        if (subjects.isEmpty()) {
            AppCardPadded {
                EmptyState(
                    icon = AppIcons.School,
                    title = "Sin materias",
                    message = "Agrega tu horario para llevar el control de faltas por materia."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "Total de faltas: ${subjects.sumOf { absences[it] ?: 0 }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(subjects, key = { it }) { s ->
                    val count = absences[s] ?: 0
                    AppCard {
                        Row(
                            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            IconAction(AppIcons.Remove, "Quitar falta", { vm.changeAbsences(s, -1) })
                            Text(
                                count.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(36.dp)
                            )
                            IconAction(AppIcons.Add, "Agregar falta", { vm.changeAbsences(s, 1) })
                        }
                    }
                }
            }
        }
    }
}
