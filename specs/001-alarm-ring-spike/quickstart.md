# Quickstart — Alarm Ring Spike

Cómo construir, instalar y probar este spike en un dispositivo Android.

## Pre-requisitos

- POCO F5 (o equivalente Android 12+) conectado por USB con depuración activa (`Opciones de desarrollador` → `Depuración USB` ON).
- `JAVA_HOME` apuntando al JBR de Android Studio:
  ```powershell
  $env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
  ```
  (Configurado persistente para el usuario por el bootstrap.)
- Build del proyecto:
  ```bash
  ./gradlew assembleDebug
  ```

## Instalación

```bash
./gradlew installDebug
```

Alternativa con Android CLI:
```bash
android run --apks=app/build/outputs/apk/debug/app-debug.apk
```

## Primera ejecución

1. Abrir Cue desde el launcher del teléfono.

2. **Pantalla de Onboarding HyperOS** aparece automáticamente listando los permisos pendientes (un POCO F5 nuevo tendrá los 8 sin conceder). Por cada item:

   ### Permisos verificables (5)
   | Permiso | Cómo concederlo |
   |---|---|
   | **Optimización de batería** | Tap "Conceder" → deep link a Ajustes → "Sin restricciones" → atrás |
   | **SYSTEM_ALERT_WINDOW** | Tap "Conceder" → toggle ON → atrás |
   | **USE_FULL_SCREEN_INTENT** | Tap "Conceder" → toggle ON → atrás |
   | **SCHEDULE_EXACT_ALARM** | Tap "Conceder" → toggle ON → atrás |
   | **POST_NOTIFICATIONS** | Tap "Conceder" → diálogo runtime → Permitir |

   ### Permisos HyperOS no verificables (3) — sólo guía visual

   | Permiso | Cómo concederlo manualmente |
   |---|---|
   | **Autostart** | Tap "Cómo concederlo" → seguir instrucciones (Seguridad → Permisos → Autostart → Cue → ON) → volver a Cue → tap "Ya lo hice" |
   | **Mostrar en pantalla de bloqueo** | Tap "Cómo concederlo" → seguir instrucciones (Ajustes → Aplicaciones → Cue → Otros permisos → Mostrar en pantalla de bloqueo → ON) → "Ya lo hice" |
   | **Ventanas emergentes en background** | Tap "Cómo concederlo" → seguir instrucciones (Ajustes → Aplicaciones → Cue → Otros permisos → Mostrar ventanas emergentes mientras se ejecuta en segundo plano → ON) → "Ya lo hice" |

3. Cuando los 8 items quedan ✅, el onboarding se cierra y aparece el botón **"Disparar alarma de prueba"** en `MainScreen`.

## Test del camino feliz (Acceptance Scenario 1 del spec)

1. En `MainScreen`, tap "Disparar alarma de prueba".
2. **Esperado**: la pantalla cambia inmediatamente a `AlarmRingActivity` mostrando:
   - Hora actual (formato `HH:mm`).
   - Label "Alarma de prueba".
   - Botón "Aceptar" centrado.
   - Tono sonando en loop.
   - Teléfono vibrando con patrón.
3. Tap "Aceptar".
4. **Esperado**:
   - Sonido se detiene en < 500 ms percibidos.
   - Vibración se detiene.
   - `AlarmRingActivity` se cierra.
   - Vuelves a `MainScreen` (estado anterior).

## Pruebas de los 5 escenarios (SC-001)

Para cada uno, repetir 5 veces presionando "Disparar alarma de prueba". Resultado esperado: 5/5 éxitos por escenario, 25/25 totales.

### Escenario A: App en foreground
Ya cubierto arriba.

### Escenario B: App en background reciente
1. Abrir Cue.
2. Presionar "Disparar alarma de prueba".
3. **Inmediatamente** (antes de que la `AlarmRingActivity` aparezca), presionar Home.
4. **Esperado**: la `AlarmRingActivity` aparece de todos modos, sobre el launcher.

### Escenario C: Pantalla apagada
1. Abrir Cue.
2. Presionar "Disparar alarma de prueba".
3. **Inmediatamente** presionar el botón de power para apagar la pantalla.
4. **Esperado**: tras 1-3 segundos, la pantalla se enciende automáticamente mostrando la `AlarmRingActivity`.

### Escenario D: Otra app en uso activo
1. Abrir Cue.
2. Presionar "Disparar alarma de prueba".
3. **Inmediatamente** cambiar a otra app (recents → tap otra app o abrir YouTube/Chrome).
4. **Esperado**: la `AlarmRingActivity` aparece sobre la otra app, capturando el foco.

### Escenario E: Lock screen
1. Abrir Cue.
2. Presionar "Disparar alarma de prueba".
3. **Inmediatamente** presionar power para bloquear (no apagar, sólo lockear).
4. **Esperado**: tras 1-3 segundos, la pantalla se enciende y la `AlarmRingActivity` aparece **encima** del lock screen (no detrás).

## Pruebas de los demás Success Criteria

### SC-002 — Onboarding detecta cada revocación
Para cada permiso verificable:
1. Ir a Ajustes y revocarlo.
2. Volver a Cue (foreground).
3. **Esperado**: el onboarding re-aparece con ese permiso específico marcado como faltante.
4. Re-conceder y verificar que el onboarding lo quita.

### SC-003 — Dismiss < 500 ms
Subjetivo. Al tap "Aceptar", el silencio debe sentirse inmediato. Si percibes lag (>1 segundo), revisar logcat:
```bash
adb logcat -s AlarmRingService AlarmRinger
```

### SC-004 — Onboarding completable en < 5 min sin docs externos
Cronometrar la primera vez. Las instrucciones de cada item deben bastar — si necesitas Google externo para saber dónde está un toggle, la copia del onboarding falla y hay que mejorarla.

### SC-005 — Doble-click no duplica audio
Tap "Disparar alarma de prueba" dos veces seguidas en < 1 segundo. Debe haber **un solo loop** de tono sonando. Si oyes eco/doble, `FR-016` (idempotencia del service) falla.

## Comandos de diagnóstico

```bash
# Logs del service y receiver
adb logcat -s AlarmRingService AlarmRinger AlarmTriggerReceiver

# Verificar permisos concedidos
adb shell dumpsys deviceidle whitelist | grep com.tioben08.cue
adb shell appops get com.tioben08.cue SYSTEM_ALERT_WINDOW
adb shell appops get com.tioben08.cue USE_FULL_SCREEN_INTENT
adb shell appops get com.tioben08.cue SCHEDULE_EXACT_ALARM

# Forzar parada de la app (para repetir escenarios desde cero)
adb shell am force-stop com.tioben08.cue

# Limpiar SharedPreferences (resetear acknowledged unverifiable)
adb shell rm -f /data/data/com.tioben08.cue/shared_prefs/hyperos_perms.xml
adb shell am force-stop com.tioben08.cue
```

## Si la alarma no aparece

1. Verificar Autostart en HyperOS (sin esto, el `AlarmTriggerReceiver` no recibe el broadcast después de minutos en background).
2. Verificar SYSTEM_ALERT_WINDOW (sin esto, `startActivity` desde Service falla en HyperOS).
3. Verificar Battery optimization (sin esto, Doze puede matar el service mid-alarm).
4. Logcat: buscar `Background Activity Launch` blockings, `Service.startForeground` errors, o `Notification permission denied`.
5. Si todos los permisos están concedidos pero falla, consultar `docs/runbooks/hyperos-checklist.md` para gotchas adicionales de HyperOS por versión.

## Build limpio si algo está raro

```bash
./gradlew clean
./gradlew assembleDebug
./gradlew installDebug
```

Si `KSP` o `Hilt` reportan errores extraños, normalmente es config cache invalidación parcial — `clean` lo resuelve.
