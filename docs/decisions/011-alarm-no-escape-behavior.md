# ADR-011: Comportamiento "no-escape" de `AlarmRingActivity`

**Estado:** Aceptada
**Fecha:** 2026-05-26

## Contexto

Durante la validación manual del MVP US1 en POCO F5, se detectó que la `AlarmRingActivity` se cerraba con cualquier acción del usuario que no fuera el botón "Aceptar":

- Tap "atrás" del sistema → la Activity hacía `finish()` (comportamiento default de `ComponentActivity`).
- Gesto home / botón home → la Activity pasaba a background. **El `AlarmRingService` seguía corriendo** (audio + vibración + wake lock), pero el usuario no tenía la pantalla de alarma visible.
- Cambio a otra app desde recents → idem.
- Si el usuario además deslizaba la notificación del FGS (HyperOS lo permite aunque `setOngoing(true)`), **se quedaba sin acceso a la alarma** — el FGS seguía corriendo en background pero sin UI ni notif para apagarlo. Únicas vías de detenerlo: force-stop desde Settings o que el sistema lo matara.

Esto contradice el principio III de la constitución ("Fiabilidad de la alarma como invariante"): una alarma de Cue debe disparar y **mantenerse en pantalla hasta que el usuario ejecute el método de apagado explícito**.

## Decisión

`AlarmRingActivity` implementa un comportamiento "no-escape":

1. **Interceptar back press**: registrar un `OnBackPressedCallback(enabled = true)` cuyo `handleOnBackPressed()` es un no-op. El back se consume sin efecto.
2. **Re-lanzar al perder foco**: override `onStop()`. Si `!isChangingConfigurations && !userDismissed && AlarmRingService.isRunning`, lanzar un nuevo `Intent(this, AlarmRingActivity::class.java)` con flags `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_REORDER_TO_FRONT` y los mismos extras. La Activity vuelve al primer plano en <1 s.
3. **Flag `userDismissed`**: la única forma de salir limpiamente es que `AlarmRingScreen.onDismiss` se invoque (tap del botón Aceptar). En ese callback se marca `userDismissed = true` antes de `finish()`, y `onStop` lee ese flag para abortar el relaunch.

Esto cubre los siguientes paths de "escape" intentado:
- Back system → no-op.
- Gesto home → onStop → relaunch.
- Botón home → onStop → relaunch.
- Recents + cerrar tarea → onStop → relaunch.
- Recents + cambiar a otra app → onStop → relaunch.
- Lock manual con power → onStop → relaunch (vuelve sobre lock screen gracias a `showWhenLocked` del ADR-003).
- Llamada entrante (caso no probado en este spike) → onStop → relaunch tras la llamada.

## Razones

1. **Constitución III lo exige**: una alarma debe ser irrechazable hasta el dismiss explícito. Sin esto, "alarma" pasa a ser "notificación con sonido", que es algo distinto.
2. **El FGS no se detiene solo cuando la Activity desaparece**. Antes del fix, el usuario podía perder visibilidad de la alarma con un swipe accidental sin tener forma de pararla, dejando el sonido corriendo en background. Esto era un bug crítico.
3. **El back block + relaunch combinados son el patrón documentado** que usan AOSP DeskClock, Google Clock y Samsung Clock. No estamos inventando — estamos siguiendo el estándar de apps de alarma serias.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| **Solo bloquear back, no relaunch** | Simple | Gesto home y otras vías siguen permitiendo escape | ❌ Insuficiente |
| **Sticky activity con `taskAffinity=""` + `singleInstance`** | Garantiza que solo hay una instancia | No previene background — onStop sigue ocurriendo | ❌ No suficiente solo |
| **Overlay `TYPE_APPLICATION_OVERLAY` en lugar de Activity** | Imposible de "salir" porque no es Activity | No se dibuja sobre lock screen seguro (ADR-003). Requiere `SYSTEM_ALERT_WINDOW` prominente. | ❌ Rechazado |
| **`startLockTask()` / Pinned Mode** | Bloquea TODO incluido status bar | Requiere device owner o pedir explícitamente al usuario, UX intrusiva | ❌ Overkill |
| **Back block + onStop relaunch** | Patrón estándar AOSP DeskClock, no requiere permisos extra, no degrada UX más allá del propósito de la alarma | El primer frame del launcher puede verse brevemente (<1 s) durante el relaunch | ✅ **Elegido** |

## Consecuencias

### Positivas
- La alarma cumple el invariante de la constitución III.
- El usuario no puede perder accidentalmente la pantalla de alarma.
- Funciona en HyperOS sin depender de toggles adicionales más allá de los del ADR-runbook.

### Negativas
- Durante un gesto home se ve un flash brevísimo del launcher (~200-500 ms) antes de que la Activity vuelva. Inevitable sin permisos draconianos.
- Si el flujo de dismiss tuviera un bug y el flag `userDismissed` no se setea, la Activity entraría en un loop de relaunch. Mitigación: si por alguna razón el flag no se setea pero `AlarmRingService.isRunning == false`, el relaunch no ocurre (segundo guard en `onStop`).

### Neutrales
- El comportamiento puede sorprender al usuario la primera vez que lo encuentra ("¿por qué no puedo salir?"). El onboarding HyperOS (US2) ya prepara al usuario para que entienda que esto es una alarma, no una notificación pasiva.

## Implementación

```kotlin
@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    private var alarmLabel: String = AlarmActions.DEFAULT_LABEL
    private var dismissKind: String = AlarmActions.DEFAULT_DISMISS_METHOD_KIND
    private var userDismissed: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        // Block back: la alarma exige acción explícita.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )

        // ... extras parsing + setContent con onDismiss = { method ->
        //     userDismissed = true
        //     viewModel.onUserDismissed(method)
        //     finish()
        // }
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        if (userDismissed) return
        if (!AlarmRingService.isRunning) return

        val relaunchIntent = Intent(applicationContext, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            putExtra(AlarmActions.EXTRA_ALARM_LABEL, alarmLabel)
            putExtra(AlarmActions.EXTRA_DISMISS_METHOD_KIND, dismissKind)
        }
        startActivity(relaunchIntent)
    }
}
```

## Verificación

Manualmente verificado en POCO F5 con HyperOS (2026-05-26):

- ✅ Back press durante la alarma → no pasa nada.
- ✅ Gesto home durante la alarma → flash del launcher, Activity vuelve en <1 s.
- ✅ Recents + cerrar tarea → Activity vuelve.
- ✅ Recents + cambiar a otra app → Activity vuelve.
- ✅ Tap "Aceptar" → dismiss limpio sin relaunch (no loop).

## Referencias

- [AOSP DeskClock — AlarmActivity](https://android.googlesource.com/platform/packages/apps/DeskClock/+/refs/heads/master/src/com/android/deskclock/alarms/AlarmActivity.java) — implementa back block + onStop relaunch en el mismo patrón.
- [developer.android.com/guide/navigation/predictive-back-gesture](https://developer.android.com/guide/navigation/predictive-back-gesture) — para entender qué pasa con el gesto back predictivo de Android 14+.
- Constitución III (fiabilidad de la alarma como invariante).
- ADR-003 (showWhenLocked + turnScreenOn).
- Spec §FR-017, §FR-018.
