package com.conectacecyte.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.toHHmm
import com.conectacecyte.app.notify.ReminderScheduler

@Composable
fun NotificationsDialog(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onTest: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }

    val allowed = remember(refresh) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val exactOk = remember(refresh) { ReminderScheduler.canExact(context) }

    fun needsRuntimePermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    fun requestIfNeeded() {
        if (needsRuntimePermission()) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // ajuste no disponible en este teléfono
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notificaciones") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!allowed) {
                    Text(
                        "Las notificaciones están desactivadas para esta app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = {
                        if (needsRuntimePermission()) requestIfNeeded()
                        else openSettings(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }) { Text("Permitir notificaciones") }
                }

                // ----- Clases
                ToggleRow(
                    title = "Al iniciar cada clase",
                    subtitle = "Te avisa cuál es la clase siguiente (o si sigue el descanso).",
                    checked = settings.classNotify,
                    onCheckedChange = { on ->
                        onChange { it.copy(classNotify = on) }
                        if (on) requestIfNeeded()
                    }
                )
                if (settings.classNotify && !exactOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Text(
                        "Para que el aviso llegue justo a la hora de la clase, permite «Alarmas y recordatorios». Sin eso puede llegar con unos minutos de retraso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = {
                        openSettings(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        )
                    }) { Text("Abrir ajuste") }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // ----- Tareas de prioridad alta
                ToggleRow(
                    title = "Tareas de prioridad alta",
                    subtitle = "Recordatorios repetidos hasta que marques la tarea como hecha.",
                    checked = settings.taskNotify,
                    onCheckedChange = { on ->
                        onChange { it.copy(taskNotify = on) }
                        if (on) requestIfNeeded()
                    }
                )
                if (settings.taskNotify) {
                    IntervalRow(
                        title = "Si vence hoy (o ya venció), cada",
                        options = listOf(1, 2, 3, 4),
                        value = settings.intervalToday,
                        onPick = { v -> onChange { it.copy(intervalToday = v) } }
                    )
                    IntervalRow(
                        title = "Si vence en 1 a 3 días, cada",
                        options = listOf(3, 6, 8, 12),
                        value = settings.intervalSoon,
                        onPick = { v -> onChange { it.copy(intervalSoon = v) } }
                    )
                    IntervalRow(
                        title = "Si vence en más de 3 días o sin fecha, cada",
                        options = listOf(12, 24, 48),
                        value = settings.intervalLater,
                        onPick = { v -> onChange { it.copy(intervalLater = v) } }
                    )

                    ToggleRow(
                        title = "Horario de silencio",
                        subtitle = "No enviar recordatorios de tareas de ${settings.quietStartMin.toHHmm()} a ${settings.quietEndMin.toHHmm()}.",
                        checked = settings.quietEnabled,
                        onCheckedChange = { on -> onChange { it.copy(quietEnabled = on) } }
                    )
                    if (settings.quietEnabled) {
                        Text("Empieza a las", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(20, 21, 22, 23)) { h ->
                                PillChip(
                                    "%02d:00".format(h),
                                    selected = settings.quietStartMin == h * 60,
                                    onClick = { onChange { it.copy(quietStartMin = h * 60) } }
                                )
                            }
                        }
                        Text("Termina a las", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(6, 7, 8, 9)) { h ->
                                PillChip(
                                    "%02d:00".format(h),
                                    selected = settings.quietEndMin == h * 60,
                                    onClick = { onChange { it.copy(quietEndMin = h * 60) } }
                                )
                            }
                        }
                    }
                    Text(
                        "Ejemplo: una tarea urgente que vence hoy te avisa cada ${settings.intervalToday} h; si vence en 2 días, cada ${settings.intervalSoon} h.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onTest, modifier = Modifier.fillMaxWidth()) {
                    Text("Enviar notificación de prueba")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun IntervalRow(title: String, options: List<Int>, value: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { h ->
                PillChip("$h h", selected = value == h, onClick = { onPick(h) })
            }
        }
    }
}
