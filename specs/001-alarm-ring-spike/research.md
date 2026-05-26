# Phase 0: Research — Alarm Ring Spike

Decisiones de implementación que los ADRs del proyecto no cubren al detalle, resueltas antes de Phase 1. Cada entrada sigue el formato Decisión / Rationale / Alternatives consideradas.

---

## R1 — API de vibración continua en Android 12+

**Decisión**: usar `VibratorManager.getDefaultVibrator()` (disponible desde API 31, nuestro `minSdk`) con `VibrationEffect.createWaveform(timings, amplitudes, repeat = 0)`. Pattern propuesto: timings `[0, 800, 400]` ms (delay inicial, vibra 800ms, pausa 400ms), `repeat = 1` (cicla desde el índice 1).

**Rationale**: `Vibrator.vibrate(long[])` está deprecado desde API 26. La nueva API es `VibrationEffect`. `createWaveform` con `repeat >= 0` es la forma documentada para un patrón cíclico controlado. El delay inicial cero evita un silencio antes del primer pulso.

**Alternatives consideradas**:
- `VibrationEffect.createOneShot(duration, amplitude)` — no cicla; requeriría re-disparar con `Handler.postDelayed`, propenso a desincronizar al apagar.
- `Vibrator.vibrate(long[], int repeat)` (la API legacy) — deprecada, sin amplitudes.
- Patrón `[0, 1000]` `repeat = 0` (sólo vibrar sin pausa) — el "buzz" continuo sin pausas es desagradable y poco identificable como "alarma".

**Referencia**: [developer.android.com/reference/android/os/VibrationEffect](https://developer.android.com/reference/android/os/VibrationEffect)

---

## R2 — Tono por defecto del sistema con fallback

**Decisión**:
```kotlin
val toneUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    ?: Uri.parse("android.resource://${context.packageName}/${R.raw.default_alarm}")
```

`R.raw.default_alarm` es un `.ogg` Vorbis ~30 KB, libre de royalties, incluido en `app/src/main/res/raw/`.

**Rationale**: `getDefaultUri(TYPE_ALARM)` puede devolver `null` en OEMs raros o cuando el usuario eliminó el ringtone por defecto. El fallback en `res/raw/` está siempre disponible (incluso en device-protected storage — relevante cuando ADR-004 entre en juego). `MediaPlayer.setDataSource(context, uri)` acepta ambos formatos transparentemente.

**Alternatives consideradas**:
- URI hardcoded de un ringtone específico (`content://media/internal/audio/media/123`) — frágil entre OEMs y entre versiones de Android.
- Sin fallback — riesgo de `IOException` al `setDataSource` si default URI es null.
- MP3 en lugar de OGG — OGG/Vorbis es más eficiente en peso y soportado nativamente desde API 4.

**Referencia**: [developer.android.com/reference/android/media/RingtoneManager](https://developer.android.com/reference/android/media/RingtoneManager)

---

## R3 — Verificación runtime de cada permiso

**Decisión por permiso**:

| Permiso | API de verificación | Severity |
|---|---|---|
| `IGNORE_BATTERY_OPTIMIZATIONS` | `PowerManager.isIgnoringBatteryOptimizations(pkg)` | CRITICAL |
| `SYSTEM_ALERT_WINDOW` | `Settings.canDrawOverlays(context)` | CRITICAL |
| `USE_FULL_SCREEN_INTENT` | `NotificationManager.canUseFullScreenIntent()` (API 34+) | CRITICAL |
| `SCHEDULE_EXACT_ALARM` | `AlarmManager.canScheduleExactAlarms()` (API 31+) | CRITICAL |
| `POST_NOTIFICATIONS` | `ContextCompat.checkSelfPermission(POST_NOTIFICATIONS) == PERMISSION_GRANTED` | CRITICAL |
| Autostart (HyperOS) | **Sin API pública** — usuario marca como "ya hecho" | CRITICAL_UNVERIFIABLE |
| Mostrar en lock screen (HyperOS) | **Sin API pública** | CRITICAL_UNVERIFIABLE |
| Ventanas emergentes en background (HyperOS) | **Sin API pública** (vinculado conceptualmente a `SYSTEM_ALERT_WINDOW` pero capa MIUI propia) | CRITICAL_UNVERIFIABLE |

**Rationale**: las APIs Android-puras dan estado verificable. Los toggles HyperOS-only no exponen API — el onboarding muestra el item con instrucciones y deep link a Ajustes generales de la app; el usuario presiona "Ya lo hice" y la app persiste ese acknowledgment en `SharedPreferences`. No podemos confirmar técnicamente que esté concedido, sólo confiamos en el usuario.

**Alternatives consideradas**:
- Inspeccionar logcat o `dumpsys` para verificar Autostart — no oficial, requiere permiso debug, frágil entre versiones de HyperOS.
- Asumir que todos están concedidos si la alarma de prueba dispara correctamente — circular, requiere triggerar para verificar.
- Pedir al usuario que pruebe el dispari y reportar — degrada UX significativamente.

**Referencias**:
- [developer.android.com/reference/android/os/PowerManager#isIgnoringBatteryOptimizations](https://developer.android.com/reference/android/os/PowerManager#isIgnoringBatteryOptimizations%28java.lang.String%29)
- [developer.android.com/reference/android/provider/Settings#canDrawOverlays](https://developer.android.com/reference/android/provider/Settings#canDrawOverlays%28android.content.Context%29)
- `docs/runbooks/hyperos-checklist.md` para deep links de cada toggle.

---

## R4 — Background Activity Launch (Android 15+) desde Service

**Decisión**: cuando `AlarmRingService` lance `AlarmRingActivity` con `context.startActivity(intent, bundle)`, el `bundle` se construye:

```kotlin
val options = ActivityOptions.makeBasic()
    .setPendingIntentBackgroundActivityStartMode(
        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
    )
val bundle = options.toBundle()
context.startActivity(intent, bundle)
```

**Rationale**: ADR-005. Desde Android 15, el privilegio del creador del PendingIntent no se hereda automáticamente. El opt-in explícito vía `ActivityOptions` es la forma documentada de declarar la intención. En versiones anteriores el método se ignora silenciosamente (compatibilidad hacia atrás), así que no necesitamos guard `Build.VERSION`.

**Actualización 2026-05-26**: este research describía además aplicar el bundle BAL al **crear** PendingIntents para `setFullScreenIntent` y similares. **Eso resultó incorrecto en Android 15+** — lanza `IllegalArgumentException` al crear el PendingIntent. El BAL opt-in solo se aplica al ejecutar (`startActivity(intent, options)` directo del Service, que es lo que ya hace `AlarmRingService.handleRing`). Para los PendingIntents de notificación, se eliminó el bundle BAL y se eliminó el `setFullScreenIntent` (ver ADR-005 § Actualización 2026-05-26 y ADR-011).

**Alternatives consideradas**:
- Confiar en BAL implícito heredado del FGS — Android 15+ ya no lo concede automáticamente.
- Lanzar la Activity desde el `BroadcastReceiver` directamente (saltándose el service) — viola separación de responsabilidades; el receiver debe retornar rápido y delegar al service.
- Forzar BAL vía `SYSTEM_ALERT_WINDOW` ya concedido — funciona pero acopla la Activity al permiso de overlay; opt-in explícito es el camino oficial.

**Referencia**: [developer.android.com/guide/components/activities/background-starts](https://developer.android.com/guide/components/activities/background-starts)

---

## R5 — Theme fullscreen para AlarmRingActivity

**Decisión**: añadir en `values/themes.xml`:

```xml
<style name="Theme.Cue.Fullscreen" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="android:windowFullscreen">true</item>
    <item name="android:windowBackground">@android:color/black</item>
    <item name="android:statusBarColor">@android:color/transparent</item>
    <item name="android:navigationBarColor">@android:color/transparent</item>
    <item name="android:windowLayoutInDisplayCutoutMode">shortEdges</item>
</style>
```

Y en el manifest, `<activity android:theme="@style/Theme.Cue.Fullscreen" ... />`.

**Rationale**: la pantalla de alarma ocupa el 100% del display. ActionBar/status bar son distracciones que reducen la inmediatez perceptual ("¿esto es realmente una alarma?"). Fondo negro mejora la visibilidad de la hora y el botón Aceptar en lock screen apagada. `shortEdges` permite que la UI dibuje en notches/cámaras frontales sin reservar márgenes.

**Alternatives consideradas**:
- `WindowInsetsController.systemBarsBehavior` desde Kotlin — funciona pero requiere más código y se aplica después del primer frame; `windowFullscreen` se aplica desde el inicio.
- Mantener Material 3 default sin custom theme — status bar y nav bar siguen visibles, contradice la intención visual.

**Referencia**: [developer.android.com/develop/ui/views/layout/edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge) (la skill `edge-to-edge` instalada documenta el patrón).

---

## R6 — Notificación adjunta al FGS

**Decisión**: canal `alarm_ring` con `IMPORTANCE_HIGH`. Configuración:

```kotlin
NotificationCompat.Builder(context, "alarm_ring")
    .setSmallIcon(R.drawable.ic_launcher_foreground)
    .setContentTitle("Alarma de prueba")
    .setContentText("Toca para volver a la alarma")
    .setCategory(NotificationCompat.CATEGORY_ALARM)
    .setPriority(NotificationCompat.PRIORITY_MAX)
    .setOngoing(true)
    .setOnlyAlertOnce(true)
    .setSound(null)  // El audio lo da el service, no la notif
    .setFullScreenIntent(activityPendingIntent, true)
    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    .build()
```

Canal creado en `CueApplication.onCreate()` con `setSound(null, null)` y `setBypassDnd(false)` (DND lo respeta el `MediaPlayer` vía `USAGE_ALARM`; la notificación es secundaria).

**Rationale**: la notificación es **obligatoria** para todo FGS (Android 8+). `CATEGORY_ALARM` da el tratamiento del sistema. `setOngoing(true)` evita que el usuario la deslice por accidente. `setFullScreenIntent` es el fallback de ADR-003: si la Activity no logra lanzarse (caso raro), la notificación queda visible y abrir la Activity al tocarla.

**Alternatives consideradas**:
- Notificación silenciosa sin `IMPORTANCE_HIGH` — el FGS no podría usar `setFullScreenIntent` como fallback.
- Sin canal dedicado, usando canal default — pierde el flag `BypassDnd`/`category` específico.

**Referencia**: [developer.android.com/develop/ui/views/notifications/channels](https://developer.android.com/develop/ui/views/notifications/channels)

---

## R7 — Wake lock en AlarmRingService

**Decisión**:
```kotlin
val wl = powerManager.newWakeLock(
    PowerManager.PARTIAL_WAKE_LOCK,
    "Cue:AlarmRing"
)
wl.acquire()  // Sin timeout — duración indeterminada hasta dismiss
```

Liberación en `onDestroy()` y en cualquier path de salida (try/finally o método dedicado `releaseResources()`).

**Rationale**: garantiza CPU activa durante el sonido aunque el usuario no toque la pantalla por minutos. `PARTIAL` es suficiente porque la `Activity` se encarga de encender la pantalla con `turnScreenOn` — no necesitamos `SCREEN_BRIGHT_WAKE_LOCK` que además está deprecado. Tag `Cue:AlarmRing` identificable en logcat y dumpsys. Sin timeout es seguro porque el dismiss obligatorio lo libera; en el caso patológico de leak, el `onDestroy` del service lo limpia.

**Alternatives consideradas**:
- `SCREEN_DIM_WAKE_LOCK` o `SCREEN_BRIGHT_WAKE_LOCK` — ambos deprecados desde API 17.
- Sin wake lock — riesgo de Doze deteniendo el CPU mid-alarm; el audio se cortaría.
- `acquire(60_000)` con timeout — alarma duraría máximo 1 min, contradice el modelo (el usuario decide cuándo apagar).

**Referencia**: [developer.android.com/training/scheduling/wakelock](https://developer.android.com/training/scheduling/wakelock)

---

## R8 — Compose en Activity sobre lock screen (cold start)

**Decisión**: `AlarmRingActivity : ComponentActivity()` con `setContent { CueTheme { AlarmRingScreen(...) } }` directamente en `onCreate`. Sin pre-warming, sin View intermedia, sin splash custom.

**Rationale**: Compose en cold start tiene latencia <300 ms en hardware moderno (Compose toolchain optimizada desde 2024). POCO F5 (Snapdragon 7+ Gen 2, 8 GB RAM) está sobrado. El spike puede aceptar esa latencia sin pre-warming. Pre-instanciar la Activity en `Application.onCreate` añade complejidad y ahorra <100ms en el caso medio.

**Alternatives consideradas**:
- View tradicional con XML — viola directriz de proyecto ("no XML views legacy", `CLAUDE.md`).
- Pre-cargar `AlarmRingActivity` en background con `taskAffinity` cuidado — over-engineering. Si en producción la latencia es perceptible (>500ms en SC-001), se evalúa entonces.
- Splash dedicado para tapar la latencia — añade un frame innecesario.

**Referencia**: [developer.android.com/develop/ui/compose/performance/bestpractices](https://developer.android.com/develop/ui/compose/performance/bestpractices)

---

## R9 — Cómo dispara el botón al broadcast (in-app vs system)

**Decisión**: `MainViewModel.onTriggerPressed()` envía un broadcast **explícito** y **local a la app**:

```kotlin
context.sendBroadcast(
    Intent("com.tioben08.cue.action.TRIGGER_ALARM").apply {
        setPackage(context.packageName)  // Explicit — sólo nuestro receiver
        putExtra("alarm.id", 0L)
        putExtra("alarm.label", "Alarma de prueba")
    }
)
```

**Rationale**: el broadcast explícito (`setPackage`) garantiza que sólo `AlarmTriggerReceiver` lo recibe (no otras apps maliciosas con manifest filter). Mismo intent action que usará la feature 2 (scheduling) cuando `AlarmManager.setAlarmClock` con un `PendingIntent.getBroadcast` lo dispare — así no refactorizamos el receiver al añadir scheduling.

**Alternatives consideradas**:
- Llamada directa: `MainViewModel` invocaría directamente al service vía `context.startForegroundService(...)` — funcionaría pero rompe la simetría con la feature 2 que sí necesita broadcast (porque viene de `AlarmManager`).
- `LocalBroadcastManager` — deprecado desde androidx 1.1.0.
- Broadcast implícito sin `setPackage` — vulnerable a sniffing por otras apps.

**Referencia**: [developer.android.com/develop/background-work/background-tasks/broadcasts](https://developer.android.com/develop/background-work/background-tasks/broadcasts)

---

## Resumen

Todos los `NEEDS CLARIFICATION` potenciales resueltos. Sin ítems abiertos al pasar a Phase 1.
