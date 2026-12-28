package com.conectacecyte.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.notify.Notifier
import com.conectacecyte.app.ui.EditTimetableScreen
import com.conectacecyte.app.ui.MainShell
import com.conectacecyte.app.ui.theme.ConectaTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Notifier.ensureChannels(this)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val loaded = settings
            if (loaded != null) {
                ConectaTheme(loaded) { AppRoot(vm, loaded) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /** Al tocar una notificación se abre la pestaña correspondiente (0 = Inicio, 2 = Tareas). */
    private fun handleIntent(intent: Intent?) {
        val tab = intent?.getIntExtra(Notifier.EXTRA_TAB, -1) ?: -1
        if (tab in 0..3) vm.setTab(tab)
    }
}

@Composable
private fun AppRoot(vm: MainViewModel, settings: AppSettings) {
    val draft by vm.editDraft.collectAsStateWithLifecycle()
    val current = draft
    if (current != null) {
        BackHandler { vm.cancelEdit() }
        EditTimetableScreen(
            initial = current,
            onSave = vm::saveTimetable,
            onCancel = vm::cancelEdit
        )
    } else {
        MainShell(vm = vm, settings = settings)
    }
}
