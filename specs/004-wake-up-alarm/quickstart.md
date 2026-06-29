# Quickstart: Wake-Up Alarm

**Phase**: 1

## Comandos

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest    # con device

android run --apks=app/build/outputs/apk/debug/app-debug.apk
```

## Orden de desarrollo recomendado

1. **Migración Room** (`MIGRATION_2_3` + `WakeUpAlarmEntity` + DAO + tabla creada al boot). Verifica con test instrumented.
2. **Dominio puro**: `WakeUpAlarm` + `WakeUpStage` + invariantes + tests JVM.
3. **Repository** (interface en domain, impl en data) + mapper.
4. **Use cases**: `Configure`, `RegisterQr`, `Get`, `InitializeFromLegacy`. Tests JVM.
5. **Scheduler**: `WakeUpScheduler` interface + `AndroidWakeUpScheduler` impl con `setAlarmClock`. Sin test instrumented (manual valida).
6. **AlarmActions**: añadir constantes `ACTION_WAKEUP_STAGE_ONE/TWO`, `EXTRA_WAKEUP_STAGE`.
7. **AlarmRingService**: extender `handleRing` para reconocer extras de wakeup. Etapa 1 → notif + audio sin FSI. Etapa 2 → flujo normal de cue con QR (reusa código de feature 003).
8. **Canal `wake_up_stage_one`** en `CueApplication.createRoutineChannels()`.
9. **UI**: `WakeUpAlarmCard` en `NowScreen` + `WakeUpAlarmConfigDialog`. ViewModel.
10. **ADR-022** + runbook manual.
11. **Init use case** llamado desde `CueApplication.onCreate` con guard.
12. **Build verde** + tests JVM verdes + instalación en POCO F5.
13. **Verificación manual** del runbook.

## Test manual mínimo

1. Configurar despertador a una hora 5 min en el futuro.
2. Verificar que suena (audio suave + notif visible).
3. Verificar que NO abre full-screen.
4. Apagar via "Apagar" en notif → silencia.
5. Esperar 15 min más → suena etapa 2 (audio fuerte + full-screen + visor QR).
6. Escanear QR registrado → silencia.
7. Repetir variación: ignorar etapa 1 → confirmar etapa 2 sí dispara.

## No-go list

- ❌ Añadir variante `DismissMethod.WakeUpStageTwo` — reusar `QrScan`.
- ❌ Más de un despertador simultáneo.
- ❌ Configurar gap (queda en 15 min v1).
- ❌ Smart wake-up window (cycle detection).
- ❌ Streaks / gamification.
- ❌ Por-día-de-semana scheduling.
