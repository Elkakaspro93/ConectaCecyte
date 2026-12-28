package com.conectacecyte.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.conectacecyte.app.data.AppRepository
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.GradeEntry
import com.conectacecyte.app.data.TaskItem
import com.conectacecyte.app.data.ThemeMode
import com.conectacecyte.app.data.Timetable
import com.conectacecyte.app.notify.Notifier
import com.conectacecyte.app.notify.ReminderScheduler
import com.conectacecyte.app.ocr.GridDetector
import com.conectacecyte.app.ocr.ParseResult
import com.conectacecyte.app.ocr.ScheduleOcr
import com.conectacecyte.app.ocr.ScheduleParser
import com.conectacecyte.app.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OcrState {
    data object Idle : OcrState
    data object Running : OcrState
    data class Error(val message: String) : OcrState
}

enum class PomoMode(val label: String, val minutes: Int) {
    FOCUS("Enfoque", 25),
    SHORT("Descanso", 5),
    LONG("Descanso largo", 15)
}

data class PomoState(
    val mode: PomoMode = PomoMode.FOCUS,
    val running: Boolean = false,
    val endAtMs: Long = 0L,
    val remainingMs: Long = PomoMode.FOCUS.minutes * 60_000L,
    val sessions: Int = 0,
    val justFinished: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application)

    /** null mientras se cargan los ajustes guardados (evita un parpadeo de tema). */
    val settings: StateFlow<AppSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val timetable: StateFlow<Timetable> =
        repo.timetable.stateIn(viewModelScope, SharingStarted.Eagerly, Timetable())

    val tasks: StateFlow<List<TaskItem>> =
        repo.tasks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val grades: StateFlow<List<GradeEntry>> =
        repo.grades.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val absences: StateFlow<Map<String, Int>> =
        repo.absences.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _scheduleImage = MutableStateFlow<Bitmap?>(null)
    val scheduleImage: StateFlow<Bitmap?> = _scheduleImage.asStateFlow()

    private val _ocrState = MutableStateFlow<OcrState>(OcrState.Idle)
    val ocrState: StateFlow<OcrState> = _ocrState.asStateFlow()

    /** Si no es null se muestra el editor de tabla con este borrador. */
    private val _editDraft = MutableStateFlow<Timetable?>(null)
    val editDraft: StateFlow<Timetable?> = _editDraft.asStateFlow()

    /** Pestaña seleccionada (vive aquí para no perderla al abrir el editor). */
    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    private val _pomo = MutableStateFlow(PomoState())
    val pomo: StateFlow<PomoState> = _pomo.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val file = repo.imageFile
            if (file.exists()) _scheduleImage.value = BitmapFactory.decodeFile(file.absolutePath)
        }
        // Cualquier cambio en ajustes, horario o tareas vuelve a programar las alarmas de aviso
        viewModelScope.launch {
            combine(repo.settings, repo.timetable, repo.tasks) { _, _, _ -> 0 }
                .collectLatest {
                    delay(400)
                    try {
                        ReminderScheduler.rescheduleAll(getApplication<Application>())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // programar avisos nunca debe romper la app
                    }
                }
        }
    }

    // ---------- Notificaciones ----------

    fun updateNotify(transform: (AppSettings) -> AppSettings) {
        val current = settings.value ?: return
        viewModelScope.launch { repo.saveNotifySettings(transform(current)) }
    }

    fun sendTestNotification() {
        Notifier.postTest(getApplication<Application>())
    }

    fun setTab(index: Int) { _tab.value = index }

    // ---------- OCR ----------

    fun processImage(uri: Uri) {
        if (_ocrState.value is OcrState.Running) return
        viewModelScope.launch {
            _ocrState.value = OcrState.Running
            try {
                val app = getApplication<Application>()
                val bitmap = withContext(Dispatchers.IO) {
                    ImageUtils.loadBitmap(app, uri).also { ImageUtils.saveJpeg(it, repo.imageFile) }
                }
                _scheduleImage.value = bitmap

                val ocr = ScheduleOcr.recognize(bitmap)
                val grid = withContext(Dispatchers.Default) {
                    runCatching { GridDetector.detect(bitmap) }.getOrNull()
                }
                when (val result = ScheduleParser.parse(ocr.elements, ocr.lines, grid)) {
                    is ParseResult.Success -> {
                        _editDraft.value = result.timetable
                        _ocrState.value = OcrState.Idle
                    }
                    is ParseResult.Failure -> _ocrState.value = OcrState.Error(result.reason)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ocrState.value = OcrState.Error("No se pudo leer la imagen: ${e.message ?: "error desconocido"}")
            }
        }
    }

    fun dismissOcrError() { _ocrState.value = OcrState.Idle }

    // ---------- Horario ----------

    fun startEdit() {
        val current = timetable.value
        _editDraft.value = if (current.slots.isEmpty()) Timetable.template() else current
    }

    fun cancelEdit() { _editDraft.value = null }

    fun saveTimetable(t: Timetable) {
        viewModelScope.launch {
            repo.saveTimetable(t)
            _editDraft.value = null
        }
    }

    fun clearTimetable() {
        viewModelScope.launch {
            repo.saveTimetable(Timetable())
            withContext(Dispatchers.IO) { repo.imageFile.delete() }
            _scheduleImage.value = null
        }
    }

    // ---------- Tareas ----------

    fun saveTask(task: TaskItem) {
        viewModelScope.launch {
            repo.updateTasks { list ->
                if (list.any { it.id == task.id }) list.map { if (it.id == task.id) task else it } else list + task
            }
        }
    }

    fun toggleTask(id: String) {
        viewModelScope.launch {
            repo.updateTasks { list -> list.map { if (it.id == id) it.copy(done = !it.done) else it } }
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repo.updateTasks { list -> list.filterNot { it.id == id } } }
    }

    fun clearDoneTasks() {
        viewModelScope.launch { repo.updateTasks { list -> list.filterNot { it.done } } }
    }

    // ---------- Calificaciones y faltas ----------

    fun addGrade(entry: GradeEntry) {
        viewModelScope.launch { repo.updateGrades { it + entry } }
    }

    fun deleteGrade(id: String) {
        viewModelScope.launch { repo.updateGrades { list -> list.filterNot { it.id == id } } }
    }

    fun changeAbsences(subject: String, delta: Int) {
        viewModelScope.launch {
            repo.updateAbsences { map ->
                val value = ((map[subject] ?: 0) + delta).coerceAtLeast(0)
                map + (subject to value)
            }
        }
    }

    // ---------- Pomodoro ----------

    fun pomoToggle() {
        val s = _pomo.value
        val now = System.currentTimeMillis()
        _pomo.value = if (s.running) {
            s.copy(running = false, remainingMs = (s.endAtMs - now).coerceAtLeast(0L))
        } else {
            s.copy(running = true, endAtMs = now + s.remainingMs, justFinished = false)
        }
    }

    fun pomoReset() {
        val s = _pomo.value
        _pomo.value = s.copy(running = false, remainingMs = s.mode.minutes * 60_000L, justFinished = false)
    }

    fun pomoSetMode(mode: PomoMode) {
        _pomo.value = _pomo.value.copy(
            mode = mode,
            running = false,
            remainingMs = mode.minutes * 60_000L,
            justFinished = false
        )
    }

    /** Se llama cuando el tiempo llega a cero: suma la sesión y pasa al siguiente modo. */
    fun pomoFinish() {
        val s = _pomo.value
        if (!s.running || System.currentTimeMillis() < s.endAtMs) return
        val sessions = if (s.mode == PomoMode.FOCUS) s.sessions + 1 else s.sessions
        val nextMode = when {
            s.mode != PomoMode.FOCUS -> PomoMode.FOCUS
            sessions % 4 == 0 -> PomoMode.LONG
            else -> PomoMode.SHORT
        }
        _pomo.value = PomoState(
            mode = nextMode,
            running = false,
            remainingMs = nextMode.minutes * 60_000L,
            sessions = sessions,
            justFinished = true
        )
    }

    // ---------- Apariencia y ajustes ----------

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { repo.setThemeMode(mode) } }
    fun setDynamic(enabled: Boolean) { viewModelScope.launch { repo.setDynamic(enabled) } }
    fun setSeedColor(argb: Long) { viewModelScope.launch { repo.setSeedColor(argb) } }
    fun setPassingGrade(value: Int) { viewModelScope.launch { repo.setPassingGrade(value) } }
    fun setShowSeconds(value: Boolean) { viewModelScope.launch { repo.setShowSeconds(value) } }
}
