<p align="center">
  <img src="docs/images/banner.svg" alt="ConectaCECyTE" width="100%">
</p>

<p align="center">
  <img alt="Versión" src="https://img.shields.io/badge/versi%C3%B3n-3.0-2A5CAA">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-100%25-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
</p>

# ConectaCECyTE

**ConectaCECyTE** es una app Android para estudiantes que convierte la foto o captura de tu horario semanal en una **tabla editable**, te dice en todo momento **qué clase tienes ahora y cuál sigue** (incluido el descanso), te **avisa cuando empieza cada clase** y te ayuda a no olvidar tus tareas.

Está pensada para horarios en tabla como los del CECyTE: columna de *Hora*, días de *Lunes a Viernes* y una fila de *Receso*.

## Capturas

<p align="center">
  <img src="docs/images/inicio.svg" alt="Pantalla de inicio" width="23%">
  <img src="docs/images/horario.svg" alt="Horario en tabla" width="23%">
  <img src="docs/images/tareas.svg" alt="Tareas" width="23%">
  <img src="docs/images/calificaciones.svg" alt="Calificaciones" width="23%">
</p>
<p align="center"><sub>Ilustraciones del diseño de la app: Inicio · Horario · Tareas · Calificaciones.</sub></p>

## ¿Qué ofrece?

### 📷 Escanea tu horario
Toma una foto, elige una imagen de la galería o crea la tabla a mano. La app detecta la tabla, lee las **horas, materias y maestros**, reconoce la fila de **receso** y hasta el **grupo y el periodo**. Antes de guardar, revisas y corriges todo en el editor.

<p align="center"><img src="docs/images/ocr-flow.svg" alt="Cómo funciona el OCR" width="90%"></p>

### 🏠 Pantalla de inicio
- Reloj y fecha, con el grupo al que perteneces.
- **En clase ahora**: materia, maestro, horario, barra de progreso y cuánto falta para que termine.
- **Siguiente**: la próxima clase, o **Descanso** cuando lo que sigue es el receso. Si ya no hay más clases hoy, te dice cuál es la primera de la siguiente jornada.
- **Clases de hoy** en forma de línea de tiempo, con el descanso incluido.
- **Próximas entregas**, para ver de un vistazo lo que viene.

### 🗓️ Horario en tabla
La misma tabla de tu horario escolar, con el día y la clase actuales resaltados. Se edita **tocando una celda** (materia y maestro, con sugerencias y autocompletado del maestro) o **la hora de una fila** (inicio, fin o marcarla como receso). Puedes agregar filas, incluir el sábado y consultar la imagen original.

### 🔔 Notificaciones
<p align="center"><img src="docs/images/notifications.svg" alt="Ejemplos de notificaciones" width="70%"></p>

- **Al iniciar cada clase**: "Empieza *Inglés 5* · Siguiente: Descanso a las 15:40 (20 min)".
- **Tareas de prioridad alta**: recordatorios repetidos hasta que las marques como hechas, y tú decides cada cuánto según la cercanía de la entrega:

  | La tarea vence… | Te recuerda cada… | Por defecto |
  |---|---|---|
  | hoy (o ya venció) | 1, 2, 3 o 4 horas | 2 h |
  | en 1 a 3 días | 3, 6, 8 o 12 horas | 6 h |
  | en más de 3 días o sin fecha | 12, 24 o 48 horas | 24 h |

  Con **horario de silencio** configurable (22:00 a 07:00 por defecto). El intervalo se acorta solo conforme se acerca la fecha de entrega.

### ✅ Tareas
Título, materia, **fecha de entrega** (con calendario) y **prioridad**. Se agrupan en *Vencidas, Hoy, Esta semana, Más adelante* y *Sin fecha*.

### 🧰 Herramientas de estudio
- **Calificaciones**: promedio por materia con el porcentaje de cada evaluación y **cuánto necesitas en lo que falta para aprobar** (la calificación mínima aprobatoria se configura).
- **Temporizador de estudio** estilo Pomodoro: enfoque de 25 min con descansos de 5 y 15.
- **Control de faltas** por materia.

### 🎨 Personalización
**Material You** (colores tomados de tu fondo de pantalla en Android 12+) o 10 paletas propias, con tema claro, oscuro o el del sistema.

## Ventajas

| | |
|---|---|
| 🔒 **Tus datos se quedan en tu teléfono** | Sin cuentas, sin registro y sin anuncios. |
| 📴 **El OCR funciona sin internet** | El modelo de lectura de texto viaja dentro de la app. |
| 🎯 **Hecha para horarios en tabla** | Detecta las líneas de la tabla para ubicar cada materia en su celda, en vez de adivinar por la posición del texto. |
| ✏️ **Tú tienes la última palabra** | Todo lo que lee el OCR se revisa y corrige en una tabla antes de guardarse. |
| ⏱️ **Siempre sabes qué sigue** | Clase actual, siguiente y descanso a la vista, y avisos a la hora de cada clase. |
| 🧑‍🎓 **Todo en un solo lugar** | Horario, tareas, calificaciones, faltas y temporizador de estudio. |
| ⚡ **Nativa y ligera** | 100 % Kotlin con Jetpack Compose y Material 3. |

## Cómo usarla

1. **Agrega tu horario**: en *Inicio* o *Horario* pulsa **Escanear** y toma una foto, elige una imagen o crea la tabla a mano.
2. **Revisa la tabla** que detectó la app, corrige lo que haga falta y pulsa **Guardar**.
3. **Activa los avisos** en el botón 🔔 si quieres notificaciones de clases y de tareas urgentes.

**Consejos para que el OCR lea mejor:** usa una captura de pantalla o imagen exportada de la tabla; si es foto, que sea de frente, con buena luz y con *toda* la tabla (encabezado de días y columna de horas).

## Instalación

**Requisitos:** Android 8.0 (API 26) o superior.

- **APK:** si hay una versión publicada, la encuentras en la sección [**Releases**](../../releases) del repositorio.
- **Compilar desde el código:** ver la sección *Para desarrolladores*.

## Permisos

| Permiso | Para qué se usa |
|---|---|
| Notificaciones | Avisos de inicio de clase y recordatorios de tareas. |
| Alarmas y recordatorios | Que el aviso de clase llegue a la hora exacta (opcional; sin él puede retrasarse unos minutos). |
| Iniciar al encender | Reprogramar los avisos después de reiniciar el teléfono. |

La app **no pide permiso de cámara ni de almacenamiento**: usa la cámara del sistema y el selector de fotos de Android.

## Privacidad

Horario, tareas, calificaciones y ajustes se guardan **solo en tu dispositivo**. La app no tiene cuentas, no usa servicios de análisis ni publicidad, y la lectura de texto de las imágenes ocurre en el propio teléfono.

---

## Para desarrolladores

### Tecnologías
Kotlin · Jetpack Compose · Material 3 (Material You) · DataStore · ML Kit Text Recognition (modelo incluido en la app) · AlarmManager · Android Gradle Plugin 8.7 / Kotlin 2.0.

### Compilar
1. Abre la carpeta en **Android Studio** (Ladybug o más nuevo) con **File ▸ Open…**
2. Espera el *Gradle Sync* (necesita internet la primera vez).
3. Ejecuta en un teléfono o emulador con Android 8.0+ (**Run ▶**).

Para compilar por terminal, genera una vez el *wrapper* de Gradle: `gradle wrapper --gradle-version 8.9`. La versión de la app se cambia en `app/build.gradle.kts` (`versionName` y `versionCode`).

### Estructura
```
app/src/main/java/com/conectacecyte/app/
├── MainActivity.kt / MainViewModel.kt
├── data/     Modelos (Timetable, Slot, Cell…), DataStore, lógica de "clase actual y descanso"
├── ocr/      ScheduleOcr (ML Kit) · GridDetector (líneas de la tabla) · ScheduleParser (lógica pura)
├── notify/   Notifier · ReminderScheduler (alarmas) · receivers · reglas de recordatorios
├── util/     ImageUtils
└── ui/       MainShell, HomeTab, ScheduleTab, TasksTab, ToolsTab, EditTimetableScreen,
              TimetableGrid, Dialogs, NotificationsDialog, theme/
```

### Cómo funciona el OCR
1. La imagen se orienta (EXIF) y se amplía si es pequeña.
2. `GridDetector` busca filas y columnas casi continuas de píxeles oscuros → bordes de la tabla. Si no hay cuadrícula clara (una foto, por ejemplo), el parser estima las columnas y filas por la posición de los encabezados y las horas.
3. ML Kit devuelve las palabras con su posición; `ScheduleParser` asigna cada una a su celda, separa *materia* y *maestro*, detecta el receso y corrige errores sueltos comparando con valores repetidos del mismo horario.

---

<p align="center"><sub>Hecho con Kotlin y Jetpack Compose · ConectaCECyTE 3.0</sub></p>
