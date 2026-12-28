package com.conectacecyte.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.MainViewModel
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun ScheduleTab(vm: MainViewModel, onScan: () -> Unit) {
    val timetable by vm.timetable.collectAsStateWithLifecycle()
    val image by vm.scheduleImage.collectAsStateWithLifecycle()

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(15_000L)
        }
    }
    var showImage by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!timetable.hasClasses) {
            item {
                AppCard {
                    EmptyState(
                        icon = AppIcons.Calendar,
                        title = "Aún no hay horario",
                        message = "Escanéalo con la cámara, elige una imagen o créalo a mano en una tabla."
                    ) {
                        Button(onClick = onScan) {
                            Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Agregar horario")
                        }
                        OutlinedButton(onClick = vm::startEdit) { Text("Crear tabla a mano") }
                    }
                }
            }
        } else {
            val subtitle = listOf(
                timetable.group.takeIf { it.isNotBlank() }?.let { "Grupo $it" },
                timetable.period.takeIf { it.isNotBlank() }
            ).filterNotNull().joinToString("  ·  ")
            if (subtitle.isNotBlank()) {
                item {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                val minutes = now.hour * 60 + now.minute
                val day = now.dayOfWeek.value
                val slotIndex = timetable.slots.indexOfFirst { !it.isBreak && minutes >= it.startMin && minutes < it.endMin }
                TimetableGrid(
                    timetable = timetable,
                    highlightDay = day.takeIf { it <= timetable.days },
                    highlightSlotIndex = slotIndex.takeIf { it >= 0 }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(onClick = onScan, modifier = Modifier.weight(1f)) {
                        Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Escanear")
                    }
                    Button(onClick = vm::startEdit, modifier = Modifier.weight(1f)) {
                        Icon(AppIcons.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Editar tabla")
                    }
                }
            }
            val bmp = image
            if (bmp != null) {
                item {
                    AppCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showImage = !showImage }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Imagen original", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                if (showImage) "Ocultar" else "Ver",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (showImage) {
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Imagen original del horario",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
