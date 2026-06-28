# Arquitectura — Cue

## Filosofía

**Clean Architecture estricta** (data / domain / presentation) **+ MVVM + Hilt + Room + Coroutines/Flow.** El proyecto es personal pero apunta a portfolio, así que la disciplina arquitectónica se mantiene aunque añada algo de boilerplate. La capa `domain/` no tiene una sola dependencia Android — esto hace que toda la lógica de negocio sea testeable con JUnit puro y futurea para multiplataforma (KMP) si alguna vez tiene sentido.

La feature central — el sistema de alarmas — diseña sus contratos para que el "método de apagado" sea una `sealed interface` con estrategias intercambiables (`ButtonDismiss`, `QrScanDismiss`, `MathProblemDismiss`, ...). Es la única abstracción que el diseño obliga desde día 1; el resto se añade cuando duela.

## Diagrama de alto nivel

```
┌──────────────────────────────────────────────────────────────┐
│                       presentation/                          │
│  Compose screens · ViewModels (StateFlow<UiState>) · Theme   │
└────────────────────────────────┬─────────────────────────────┘
                                 │  via interfaces
┌────────────────────────────────▼─────────────────────────────┐
│                          domain/                             │
│  Modelos puros · UseCases · Repository (interfaces)          │
│  sealed interface DismissMethod                              │
└────────────────────────────────┬─────────────────────────────┘
                                 │  implementations
┌────────────────────────────────▼─────────────────────────────┐
│                           data/                              │
│  Room (entity, DAO, DB) · Repository impl · AlarmScheduler   │
│  (AlarmManager) · Receivers · Ring Service                   │
└──────────────────────────────────────────────────────────────┘

         di/ (Hilt modules) · core/ (Clock, formatters)
```

## Capas

### `presentation/`
- Composables (pantallas + componentes reutilizables).
- ViewModels que exponen `StateFlow<UiState>`.
- Theme (colores, tipografía, shapes Material 3).
- Navegación con `androidx.navigation3`.
- Subpaquete `alarm/` para todo lo del flujo de alarmas: `AlarmListScreen`, `AlarmEditScreen`, `AlarmRingActivity` + sus VMs.

Reglas:
- Cero llamadas a Room, `AlarmManager`, `PowerManager`, ni nada Android low-level.
- Solo habla con `UseCase`s o `Repository` (vía interfaces).

### `domain/`
- Modelos puros (data classes de Kotlin sin anotaciones).
- Interfaces de `Repository` (ej. `AlarmRepository`).
- `UseCase`s — clases con un solo método `operator fun invoke(...)`.
- `sealed interface DismissMethod` con sus variantes.

Reglas:
- Cero dependencias Android. Sin imports de `androidx.*` ni `android.*`.
- Tests JUnit puros (no Robolectric, no instrumentación).

### `data/`
- `local/` — Room: `AlarmEntity`, `AlarmDao`, `CueDatabase`, `LocalAlarmDataSource`.
- `scheduler/` — `AlarmScheduler` (envuelve `AlarmManager.setAlarmClock`), `BootCompletedReceiver` para re-armar tras reinicio, `AlarmTriggerReceiver` que recibe el broadcast y lanza el ring service.
- `ringer/` — `AlarmRingService` (ForegroundService `systemExempted`) que reproduce el tono con `MediaPlayer`, adquiere `WakeLock`, vibra, y lanza `AlarmRingActivity`.
- `mapper/` — conversiones `Entity ↔ Domain`.
- `repository/` — implementación de `AlarmRepository`.

Reglas:
- La única clase que orquesta "guardar en Room + programar en AlarmManager" es `AlarmRepository`.

### `di/`
- Módulos Hilt: `DatabaseModule`, `RepositoryModule`, `SchedulerModule`.
- `@HiltAndroidApp class CueApplication`.

### `core/`
- `Clock` (interfaz para tests determinísticos sustituyendo `System.currentTimeMillis()`).
- Formatters de hora, constantes globales.

## Modelos: separación por capa

### Domain (puro)
```kotlin
data class Alarm(
    val id: Long,
    val time: LocalTime,
    val daysOfWeek: Set<DayOfWeek>,
    val label: String,
    val toneUri: String?,
    val vibrate: Boolean,
    val snoozeMinutes: Int?,
    val dismissMethod: DismissMethod,
    val enabled: Boolean,
)

sealed interface DismissMethod {
    data object ButtonTap : DismissMethod
    data class QrScan(val expectedPayload: String) : DismissMethod  // feature 003, ADR-020
    // Futuros: data class MathProblem(val difficulty: Difficulty) : DismissMethod
}

// El mapeo Routine → DismissMethod vive en el ÚNICO punto permitido:
// fun Routine.toDismissMethod() en domain/routine/RoutineDismissMethod.kt.
// El `when` exhaustivo de presentation reside en DismissComposable.kt — cualquier
// nueva variante añade rama nueva sin tocar Activity/ViewModel (Principio IV).
```

### Data/Local (Room)
Mirror de la tabla SQLite con `@Entity`, `@PrimaryKey`. Campos extra para sync futuro (`updatedAt`, `remoteId`) — se quedan como `null` por ahora.

### Data/Remote (DTO)
No aplica todavía — sin backend. Si llega, se añade carpeta `remote/` con `@Serializable` DTOs.

## Flujos principales

### Flujo: crear/editar alarma
```
User tap "Save" en AlarmEditScreen
  → AlarmEditViewModel.save()
  → SaveAlarmUseCase(alarm)
  → AlarmRepository.save(alarm)
      ├─ LocalAlarmDataSource.upsert(entity)
      └─ AlarmScheduler.schedule(alarm)  ← AlarmManager.setAlarmClock
  → StateFlow<List<Alarm>> emite la nueva lista
  → AlarmListScreen recompone
```

### Flujo: disparo de alarma
```
AlarmManager dispara PendingIntent → AlarmTriggerReceiver.onReceive(intent)
  → startForegroundService(AlarmRingService) con FGS type systemExempted
  → AlarmRingService:
      - MediaPlayer.start() con USAGE_ALARM
      - Vibrator pattern continuo
      - PowerManager partial wake lock
      - startActivity(AlarmRingActivity) con BAL opt-in
  → AlarmRingActivity full-screen sobre lock screen
  → User completa DismissMethod (botón hoy)
  → AlarmRingViewModel.dismiss()
  → DismissAlarmUseCase(alarmId)
      ├─ AlarmRingService.stop()
      └─ AlarmRepository.markFired(alarmId)  ← reprograma si recurrente
```

### Flujo: reboot
```
RECEIVE_BOOT_COMPLETED → BootCompletedReceiver
  → RescheduleAllAlarmsUseCase()
  → forEach enabled alarm: AlarmScheduler.schedule(alarm)
```

## Navegación

Grafo con `androidx.navigation3`:

| Ruta | Screen | Propósito |
|---|---|---|
| `AlarmList` | `AlarmListScreen` | Lista de alarmas, toggle on/off, FAB para nueva |
| `AlarmEdit(id?)` | `AlarmEditScreen` | Crear o editar (id null = nueva) |
| (Activity separada) | `AlarmRingActivity` | Pantalla de alarma activa sobre lock screen |

`AlarmRingActivity` **no** está en el grafo de navegación — se lanza como Activity standalone con `singleInstance + taskAffinity="" + excludeFromRecents + showWhenLocked + turnScreenOn` (ver `@docs/decisions/`).

## Testing

Estructura scaffolded:
- `src/test/` — tests unitarios (JUnit + coroutines-test).
- `src/androidTest/` — tests instrumentados (Compose UI test + Espresso).

Estrategia:
- `UseCase`s y `domain/` → tests unitarios puros, sin dependencias Android.
- ViewModels → tests unitarios con `MainDispatcherRule`, fakes de `Repository`.
- `Repository` (data layer) → tests con Room in-memory DB y fakes de `AlarmScheduler`.
- `AlarmScheduler` → test instrumentado verificando que el `PendingIntent` se programa.
- Composables individuales → tests instrumentados con `ComposeTestRule`.
- Flujo end-to-end del disparo de alarma → manual (ningún test automatizado replica fielmente Doze + lock screen).

## Sin sync remoto

No hay backend planeado. Las entidades Room tienen los campos `updatedAt` y `remoteId` (nullable) como reserva — si en el futuro se añade sync, el esquema ya está preparado y solo hace falta añadir `data/remote/` y un `SyncWorker`.
