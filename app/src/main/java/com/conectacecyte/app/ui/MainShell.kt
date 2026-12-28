package com.conectacecyte.app.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.MainViewModel
import com.conectacecyte.app.data.AppSettings
import java.io.File
import java.time.LocalTime

private val TabTitles = listOf("Inicio", "Horario", "Tareas", "Herramientas")

@Composable
fun MainShell(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    val tab by vm.tab.collectAsStateWithLifecycle()
    val ocr by vm.ocrState.collectAsStateWithLifecycle()

    var showPalette by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showScan by remember { mutableStateOf(false) }

    // Galería y cámara
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.processImage(uri)
    }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) vm.processImage(uri)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                val icons = listOf(AppIcons.Home, AppIcons.Calendar, AppIcons.Tasks, AppIcons.Apps)
                TabTitles.forEachIndexed { i, title ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { vm.setTab(i) },
                        icon = { Icon(icons[i], contentDescription = null) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            AppHeader(
                title = if (tab == 0) greeting() else TabTitles[tab],
                subtitle = "ConectaCECyTE",
                onPalette = { showPalette = true },
                onNotifications = { showNotifications = true },
                onSettings = { showSettings = true }
            )
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> HomeTab(vm, settings, onScan = { showScan = true }, onOpenTasks = { vm.setTab(2) })
                    1 -> ScheduleTab(vm, onScan = { showScan = true })
                    2 -> TasksTab(vm)
                    else -> ToolsTab(vm, settings)
                }
            }
        }
    }

    if (showPalette) {
        PaletteDialog(
            settings = settings,
            onDynamic = vm::setDynamic,
            onSeed = vm::setSeedColor,
            onDismiss = { showPalette = false }
        )
    }
    if (showNotifications) {
        NotificationsDialog(
            settings = settings,
            onChange = vm::updateNotify,
            onTest = vm::sendTestNotification,
            onDismiss = { showNotifications = false }
        )
    }
    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onThemeMode = vm::setThemeMode,
            onPassingGrade = vm::setPassingGrade,
            onShowSeconds = vm::setShowSeconds,
            onClearTimetable = {
                vm.clearTimetable()
                showSettings = false
            },
            onClearDone = vm::clearDoneTasks,
            onDismiss = { showSettings = false }
        )
    }
    if (showScan) {
        ScanOptionsDialog(
            onCamera = {
                showScan = false
                try {
                    val uri = createCameraUri(context)
                    cameraUri = uri
                    takePicture.launch(uri)
                } catch (e: Exception) {
                    Toast.makeText(context, "No se pudo abrir la cámara", Toast.LENGTH_SHORT).show()
                }
            },
            onGallery = {
                showScan = false
                pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onManual = {
                showScan = false
                vm.startEdit()
            },
            onDismiss = { showScan = false }
        )
    }
    OcrDialogs(
        state = ocr,
        onEditManually = vm::startEdit,
        onDismissError = vm::dismissOcrError
    )
}

@Composable
private fun AppHeader(
    title: String,
    subtitle: String,
    onPalette: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                subtitle.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
        IconAction(AppIcons.Palette, "Cambiar colores", onPalette)
        IconAction(AppIcons.Bell, "Notificaciones", onNotifications)
        IconAction(AppIcons.Settings, "Ajustes", onSettings)
    }
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 12 -> "Buenos días"
        h < 19 -> "Buenas tardes"
        else -> "Buenas noches"
    }
}

private fun createCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "horario_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
