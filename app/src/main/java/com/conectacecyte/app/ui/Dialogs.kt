package com.conectacecyte.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.conectacecyte.app.OcrState
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.ThemeMode
import com.conectacecyte.app.ui.theme.SeedColors

@Composable
fun PaletteDialog(
    settings: AppSettings,
    onDynamic: (Boolean) -> Unit,
    onSeed: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = dynamicSupported && settings.useDynamic

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Colores de la interfaz") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (dynamicSupported) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDynamic(!settings.useDynamic) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Material You", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Usar los colores de tu fondo de pantalla",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = settings.useDynamic, onCheckedChange = onDynamic)
                    }
                } else {
                    Text(
                        "Tu versión de Android no incluye colores dinámicos; elige una paleta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Paletas", style = MaterialTheme.typography.labelLarge)
                SeedColors.chunked(5).forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowColors.forEach { seed ->
                            val selected = !dynamicActive && seed.argb == settings.seedColor
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(seed.argb))
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onSeed(seed.argb) }
                                    .semantics { contentDescription = seed.name },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(AppIcons.Check, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onPassingGrade: (Int) -> Unit,
    onShowSeconds: (Boolean) -> Unit,
    onClearTimetable: () -> Unit,
    onClearDone: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Tema", style = MaterialTheme.typography.labelLarge)
                listOf(
                    ThemeMode.SYSTEM to "Seguir al sistema",
                    ThemeMode.LIGHT to "Claro",
                    ThemeMode.DARK to "Oscuro"
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onThemeMode(mode) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = settings.themeMode == mode, onClick = { onThemeMode(mode) })
                        Text(label)
                    }
                }

                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mostrar segundos en el reloj", Modifier.weight(1f))
                    Switch(checked = settings.showSeconds, onCheckedChange = onShowSeconds)
                }

                Spacer(Modifier.size(8.dp))
                Text("Calificación mínima aprobatoria", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconAction(AppIcons.Remove, "Bajar", { onPassingGrade((settings.passingGrade - 1).coerceAtLeast(1)) })
                    Text(
                        settings.passingGrade.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.width(56.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    IconAction(AppIcons.Add, "Subir", { onPassingGrade((settings.passingGrade + 1).coerceAtMost(100)) })
                }

                Spacer(Modifier.size(8.dp))
                TextButton(onClick = onClearDone) { Text("Borrar tareas completadas") }
                TextButton(onClick = { confirmClear = true }) {
                    Text("Borrar horario e imagen", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("¿Borrar el horario?") },
            text = { Text("Se eliminarán la tabla del horario y la imagen guardada. Tus tareas y calificaciones no se tocan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearTimetable()
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun ScanOptionsDialog(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onManual: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar horario") },
        text = {
            Column {
                OptionRow(AppIcons.Camera, "Escanear con la cámara", "Foto de frente, con toda la tabla visible", onCamera)
                OptionRow(AppIcons.Gallery, "Elegir de la galería", "Captura, foto o imagen del horario", onGallery)
                OptionRow(AppIcons.Edit, "Editar tabla a mano", "Crear o corregir materias y horas", onManual)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun OptionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OcrDialogs(state: OcrState, onEditManually: () -> Unit, onDismissError: () -> Unit) {
    when (state) {
        OcrState.Idle -> Unit
        OcrState.Running -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            confirmButton = {},
            title = { Text("Leyendo horario…") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(16.dp))
                    Text("Detectando la tabla, horas y materias")
                }
            }
        )
        is OcrState.Error -> AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text("No se pudo leer el horario") },
            text = { Text(state.message) },
            confirmButton = {
                TextButton(onClick = {
                    onDismissError()
                    onEditManually()
                }) { Text("Editar a mano") }
            },
            dismissButton = { TextButton(onClick = onDismissError) { Text("Cerrar") } }
        )
    }
}
