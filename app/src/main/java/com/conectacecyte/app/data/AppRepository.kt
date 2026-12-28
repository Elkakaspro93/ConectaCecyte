package com.conectacecyte.app.data

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "conectacecyte")

class AppRepository(private val context: Context) {

    private val timetableKey = stringPreferencesKey("timetable")
    private val tasksKey = stringPreferencesKey("tasks_v2")
    private val gradesKey = stringPreferencesKey("grades")
    private val absencesKey = stringPreferencesKey("absences")
    private val reminderLastKey = stringPreferencesKey("reminder_last")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val dynamicKey = booleanPreferencesKey("use_dynamic")
    private val seedKey = longPreferencesKey("seed_color")
    private val passKey = intPreferencesKey("passing_grade")
    private val secondsKey = booleanPreferencesKey("show_seconds")
    private val classNotifyKey = booleanPreferencesKey("class_notify")
    private val taskNotifyKey = booleanPreferencesKey("task_notify")
    private val intTodayKey = intPreferencesKey("interval_today")
    private val intSoonKey = intPreferencesKey("interval_soon")
    private val intLaterKey = intPreferencesKey("interval_later")
    private val quietOnKey = booleanPreferencesKey("quiet_enabled")
    private val quietStartKey = intPreferencesKey("quiet_start")
    private val quietEndKey = intPreferencesKey("quiet_end")

    /** Copia de la imagen original del horario. */
    val imageFile: File get() = File(context.filesDir, "horario.jpg")

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            themeMode = p[themeKey]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            useDynamic = p[dynamicKey] ?: (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S),
            seedColor = p[seedKey] ?: d.seedColor,
            passingGrade = p[passKey] ?: d.passingGrade,
            showSeconds = p[secondsKey] ?: d.showSeconds,
            classNotify = p[classNotifyKey] ?: d.classNotify,
            taskNotify = p[taskNotifyKey] ?: d.taskNotify,
            intervalToday = p[intTodayKey] ?: d.intervalToday,
            intervalSoon = p[intSoonKey] ?: d.intervalSoon,
            intervalLater = p[intLaterKey] ?: d.intervalLater,
            quietEnabled = p[quietOnKey] ?: d.quietEnabled,
            quietStartMin = p[quietStartKey] ?: d.quietStartMin,
            quietEndMin = p[quietEndKey] ?: d.quietEndMin
        )
    }

    val timetable: Flow<Timetable> = context.dataStore.data.map { decodeTimetable(it[timetableKey]) }
    val tasks: Flow<List<TaskItem>> = context.dataStore.data.map { decodeTasks(it[tasksKey]) }
    val grades: Flow<List<GradeEntry>> = context.dataStore.data.map { decodeGrades(it[gradesKey]) }
    val absences: Flow<Map<String, Int>> = context.dataStore.data.map { decodeAbsences(it[absencesKey]) }

    /** Última vez (ms) que se avisó de cada tarea de prioridad alta (id -> millis). */
    val reminderLast: Flow<Map<String, Long>> = context.dataStore.data.map { decodeLongMap(it[reminderLastKey]) }

    suspend fun setThemeMode(mode: ThemeMode) { context.dataStore.edit { it[themeKey] = mode.name } }
    suspend fun setDynamic(enabled: Boolean) { context.dataStore.edit { it[dynamicKey] = enabled } }
    suspend fun setPassingGrade(value: Int) { context.dataStore.edit { it[passKey] = value } }
    suspend fun setShowSeconds(value: Boolean) { context.dataStore.edit { it[secondsKey] = value } }

    /** Elegir una paleta manual desactiva los colores dinámicos. */
    suspend fun setSeedColor(argb: Long) {
        context.dataStore.edit {
            it[seedKey] = argb
            it[dynamicKey] = false
        }
    }

    suspend fun saveNotifySettings(s: AppSettings) {
        context.dataStore.edit {
            it[classNotifyKey] = s.classNotify
            it[taskNotifyKey] = s.taskNotify
            it[intTodayKey] = s.intervalToday
            it[intSoonKey] = s.intervalSoon
            it[intLaterKey] = s.intervalLater
            it[quietOnKey] = s.quietEnabled
            it[quietStartKey] = s.quietStartMin
            it[quietEndKey] = s.quietEndMin
        }
    }

    suspend fun setReminderLast(map: Map<String, Long>) {
        context.dataStore.edit { it[reminderLastKey] = encodeLongMap(map) }
    }

    suspend fun saveTimetable(t: Timetable) { context.dataStore.edit { it[timetableKey] = encodeTimetable(t) } }

    suspend fun updateTasks(transform: (List<TaskItem>) -> List<TaskItem>) {
        context.dataStore.edit { p -> p[tasksKey] = encodeTasks(transform(decodeTasks(p[tasksKey]))) }
    }

    suspend fun updateGrades(transform: (List<GradeEntry>) -> List<GradeEntry>) {
        context.dataStore.edit { p -> p[gradesKey] = encodeGrades(transform(decodeGrades(p[gradesKey]))) }
    }

    suspend fun updateAbsences(transform: (Map<String, Int>) -> Map<String, Int>) {
        context.dataStore.edit { p -> p[absencesKey] = encodeAbsences(transform(decodeAbsences(p[absencesKey]))) }
    }
}
