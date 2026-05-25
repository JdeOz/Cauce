# ADR-003: `AlarmRingActivity` se muestra sobre lock screen con `showWhenLocked` + `turnScreenOn`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Cuando una alarma de Cue dispara, debe aparecer una pantalla full-screen **sobre cualquier cosa que esté en el teléfono** — incluyendo la pantalla de bloqueo apagada. Hay tres mecanismos teóricamente válidos:

1. **Notificación con `setFullScreenIntent()`** — el sistema lanza la Activity asociada cuando llega la notif.
2. **`SYSTEM_ALERT_WINDOW` overlay** — dibujar UI sobre lo que sea.
3. **Activity directa con `showWhenLocked` + `turnScreenOn`** lanzada desde un FGS.

Cada uno tiene problemas:
1. En Android 14+, `USE_FULL_SCREEN_INTENT` solo se auto-concede a apps de alarma/llamada/calendario. En HyperOS necesita toggle manual extra (ADR-runbook).
2. `TYPE_APPLICATION_OVERLAY` **no se dibuja sobre lock screen seguro** — solo sobre apps.
3. Lanzar Activity desde background requiere opt-in BAL (Android 15+, ADR-005).

## Decisión

`AlarmRingActivity` se lanza **directamente desde el `AlarmRingService`** (FGS systemExempted, ADR-002) con `startActivity()` y opt-in BAL explícito. La Activity declara `showWhenLocked` y `turnScreenOn` tanto en código (`setShowWhenLocked(true)`, `setTurnScreenOn(true)`) como en el manifest (belt-and-suspenders por compatibilidad con OEMs raros).

Además, se usa una notificación con `setFullScreenIntent()` como **fallback secundario** — si la Activity falla en lanzarse (caso raro), la notificación quedará visible y abrirá la Activity al tocarla.

## Razones

1. **Es lo que hace AOSP DeskClock.** El reloj/alarma de stock Android usa este mismo combo.
2. **No depende exclusivamente de full-screen intent.** Cue funciona aun si el sistema no auto-concede `USE_FULL_SCREEN_INTENT` (común en HyperOS sin toggle).
3. **`singleInstance + taskAffinity="" + excludeFromRecents`** evita que la Activity colisione con el flujo normal de la app.

## Consecuencias

### Positivas
- Funciona sobre lock screen apagada.
- Aprovecha `TURN_SCREEN_ON` para encender la pantalla.
- Resiliente al toggle de `USE_FULL_SCREEN_INTENT`.

### Negativas
- Requiere `SYSTEM_ALERT_WINDOW` para ser **completamente robusto** en BAL (sin él, lanzar Activity desde background puede fallar silenciosamente en Android 15+ y HyperOS).
- HyperOS exige toggle manual "Mostrar ventanas emergentes en background" (ver runbook).

### Neutrales
- La pantalla pierde el lock screen del sistema momentáneamente al disparar la alarma — eso es el comportamiento deseado.

## Implementación

```xml
<!-- AndroidManifest.xml -->
<activity
    android:name=".presentation.alarm.ring.AlarmRingActivity"
    android:launchMode="singleInstance"
    android:taskAffinity=""
    android:excludeFromRecents="true"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    android:exported="false"
    android:theme="@style/Theme.Cue.Fullscreen"/>
```

```kotlin
@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        // En Android 12+ ya no hace falta dismissKeyguard explícito.
        setContent { CueTheme { AlarmRingScreen(...) } }
    }
}
```

## Referencias

- [developer.android.com/reference/android/app/Activity#setShowWhenLocked](https://developer.android.com/reference/android/app/Activity#setShowWhenLocked%28boolean%29)
- [AOSP DeskClock](https://android.googlesource.com/platform/packages/apps/DeskClock/)
- ADR-002 (FGS), ADR-005 (BAL), `docs/runbooks/hyperos-checklist.md`.
