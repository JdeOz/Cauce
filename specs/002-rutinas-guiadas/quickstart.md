# Quickstart — Feature 002: Rutinas guiadas (validación manual e instrumentada)

**Feature**: 002-rutinas-guiadas | **Date**: 2026-06-09

Plan de verificación que cubre las **6 User Stories**, los **15 Edge Cases** críticos, y los **10 Success Criteria** de `spec.md`. Para cada item: cómo testearlo manualmente en el POCO F5 y cuáles tests instrumentados/unitarios lo cubren.

## Prerequisitos

- POCO F5 con HyperOS, conectado por USB con depuración USB habilitada.
- App Cauce instalada en versión feature 002 (`./gradlew installDebug`).
- HyperOS checklist completado (Autostart, sin restricciones de batería, mostrar en lock screen, ventanas emergentes en background, notif de pantalla completa) — bien por onboarding o manual.
- Permisos runtime otorgados (Notificaciones, Alarmas exactas).

## Verificación por User Story

### US1 — Disparo y guía paso a paso de una rutina (P1)

**Setup**: Asegurar rutina Matutina activada. Cambiar la hora de disparo de Matutina a "+3 min" temporalmente para no esperar hasta las 08:00 (usar un build flavor con `Routine.matutina.copy(triggerTime = now + 3.minutes)` debug, o trick manual con cambio del reloj del sistema antes del primer arranque).

**Acceptance test manual**:

1. Bloquear el dispositivo.
2. Esperar 3 min.
3. ✅ Pantalla se enciende sola, suena el ringtone de alarma, vibra.
4. ✅ Aparece la pantalla "Rutina en ejecución" full-screen con: nombre "Matutina", indicador "Paso 1 de 12", título "Levantarme", timer visual en 01:00 (anillo).
5. Tap "Ya lo hice" en cada paso, verificar transiciones correctas.
6. En el paso 5 (Bloqueador SPF 50), pulsar "Posponer paso" → "+5 min". ✅ Pantalla se cierra. Esperar 5 min. ✅ Notif normal aparece. Tap → vuelve al paso 5 con el timer renovado a 02:00.
7. En el paso 6 (Cambiarme), pulsar "Saltar paso". ✅ Avanza inmediatamente al paso 7, sin confirmación.
8. Completar el resto. ✅ Aparece pantalla "Rutina matutina completa" con resumen (X completados, Y saltados, duración real vs estimada) + botón "Cerrar".
9. Tap "Cerrar". ✅ Vuelve a "Ahora".
10. (Edge case) Repetir y, en el paso 4, dejar el timer correr hasta 00:00. ✅ Queda en 00:00 + cambio sutil de color, sin sonido, sin auto-advance.

**Tests automatizados**:

- `AdvanceStepUseCaseTest` (unit JVM): verifica transiciones de state, contador de pasos, completed final.
- `SkipStepUseCaseTest` (unit JVM): verifica state="SKIPPED" para obligatorio, "NOT_APPLICABLE" para opcional.
- `PostponeStepUseCaseTest` (unit JVM): verifica que step.postponeOffset se acumula y started_at se desplaza.
- `RoutineRunActivityTest` (instrumentado): lanza la activity con un fake execution, verifica que muestra el paso correcto, que el tap del botón ejecuta el callback.
- `RoutineRunScreenTest` (instrumentado, sin Activity): verifica composables individualmente — botones, timer ring, indicador "Paso X de Y".
- `StepTimerRingTest` (instrumentado): verifica que el anillo se vacía proporcionalmente, color cambia al llegar a 00:00.

### US2 — Pantalla "Ahora" con tres estados (P2)

**Acceptance test manual**:

1. **Estado A (rutina activa)**: durante una matutina en curso (paso 6 de 12), salir de la app, esperar 5s, reabrir.
    - ✅ "Ahora" muestra el paso 6 con timer, botones (Ya lo hice / Posponer / Saltar paso) e indicador.
2. **Estado B (tiempo libre)**: con todas las rutinas activadas pero ninguna corriendo, abrir la app a las 10:30.
    - ✅ Muestra "Tiempo libre" sin culpa, lista de próximas 1-3 rutinas (Mediodía 13:00, Caminata 17:30, Cena 21:00).
3. **Estado C (día completo)**: completar/abandonar la nocturna a las 23:50. Abrir la app.
    - ✅ Muestra "Día completo. Próxima: Matutina a las 08:00" (la primera activada de mañana).

**Tests**:

- `GetCurrentRoutineUseCaseTest` (unit JVM, parameterized): verifica los 3 estados según un `Clock` injectable.
- `NowScreenTest` (instrumentado): verifica los 3 estados de UI.

### US3 — Activación gradual de rutinas (P3)

**Setup**: app recién instalada, sin executions previas.

**Acceptance test manual**:

1. Onboarding → "Ahora" (estado B con Matutina como próxima a las 08:00 mañana).
2. Tap botón "Ver todas las rutinas" → Lista de rutinas.
3. ✅ Ver las 5 rutinas en orden cronológico (08:00, 13:00, 17:30, 21:00, 23:30). Switch Matutina=ON, las otras 4=OFF.
4. Activar Mediodía (tap switch).
5. ✅ Switch pasa a ON. Cerrar y reabrir app — switch persiste.
6. Tap rutina Caminata (fuera del switch) → ✅ Detalle de Caminata (11 pasos efectivos por fusión del "Volver a casa").
7. Volver a Lista. Desactivar Matutina.
8. ✅ Vista del día completo: solo aparece Mediodía 13:00.

**Tests**:

- `ToggleRoutineEnabledUseCaseTest` (unit JVM): verifica persistencia + side effect de reprogramar.
- `RoutineListScreenTest` (instrumentado): verifica orden, switches, tap actions.
- `ReprogramAllAlarmsUseCaseTest` (unit JVM): verifica que al activar X, se programa la alarma de X; al desactivar Y, se cancela la de Y.

### US4 — Onboarding la primera vez (P4)

**Setup**: app recién instalada (`./gradlew uninstallDebug && ./gradlew installDebug`).

**Acceptance test manual**:

1. Abrir app por primera vez. ✅ Aparece la pantalla 6.1 (Bienvenida) con "Cauce" + explicación corta + botón "Continuar".
2. Tap "Continuar". ✅ Aparece 6.2 (Permisos) con explicación + botones "Otorgar permisos" / "Después".
3. Tap "Otorgar permisos". ✅ Diálogos nativos de runtime en secuencia (Notificaciones, Alarmas exactas).
4. ✅ Tras runtime, aparece sección "Configurar HyperOS" en la misma pantalla, con botón "Abrir checklist HyperOS".
5. Tap botón HyperOS. ✅ Navega a la pantalla HyperOsPermissionsScreen existente de feature 001.
6. Completar checklist HyperOS (o saltar con back). ✅ Vuelve al onboarding 6.2.
7. Tap "Continuar". ✅ Pantalla 6.3 (Empezar con poco) con recomendación + botón "Entendido, empezar".
8. Tap "Entendido, empezar". ✅ Va a "Ahora".
9. Cerrar y reabrir app. ✅ NO aparece onboarding — abre directo en "Ahora".

**Tests**:

- `CompleteOnboardingUseCaseTest` (unit JVM): verifica que tras onboarding, `OnboardingState.isCompleted=true`.
- `OnboardingNavigationTest` (instrumentado): verifica el flujo de las 3 pantallas + el subflow HyperOS dentro de 6.2.
- `PermissionsScreenTest` (instrumentado): verifica las dos secciones (runtime + HyperOS) y la botonera de "Después".

### US5 — Vista del día completo (P5)

**Setup**: Matutina y Cena activadas, las demás OFF.

**Acceptance test manual**:

1. Tap "Ver día completo" desde "Ahora".
2. ✅ Aparece timeline vertical con 2 bloques (Matutina 08:00 ≈ 1h, Cena 21:00 ≈ 30min). Cena es proporcionalmente más pequeño.
3. ✅ Marca visual de "ahora mismo" en la posición horaria actual.
4. Tap Cena. ✅ Navega al Detalle de Cena.
5. Back → vuelve a la Vista del día completo (no a "Ahora").

**Tests**:

- `DayTimelineScreenTest` (instrumentado): verifica solo las activadas, marcadas correctamente, "ahora" en la posición correcta.
- `GetEnabledRoutinesForTodayUseCaseTest` (unit JVM): verifica filtro por enabled.

### US6 — Detalle de rutina (P6)

**Acceptance test manual**:

1. Navegar al Detalle de Matutina (vía Lista o Día).
2. ✅ Ver nombre arriba con back. Datos generales (08:00, ~1h, 12 pasos).
3. ✅ Lista de los 12 step cards en orden con título, duración, placeholder de imagen para "Mini-estiramientos posturales".
4. ✅ No hay controles de edición.
5. Tap back → vuelve a la pantalla anterior.

**Tests**:

- `RoutineDetailScreenTest` (instrumentado).

## Verificación de Edge Cases

| # | Edge case | Cómo testear manual | Test automatizado |
|---|---|---|---|
| EC1 | Reboot entre `[trigger, trigger+15min]` | Programar Matutina a +5min, apagar dispositivo a +1min, prenderlo a +10min | `ShouldFireRoutineNowUseCaseTest` (unit JVM): ventana 15 min |
| EC2 | Reboot entre `[trigger+15min, ∞]` → Lost | Programar Matutina a +5min, apagar a +1min, prender a +25min | `ShouldFireRoutineNowUseCaseTest` boundary |
| EC3 | Rutina activa al rebootear (<2h desde disparo) → reanuda | Iniciar rutina, mid-paso 4 apagar dispositivo, prender | `ResumeRoutineAfterBootUseCaseTest` (unit JVM) + `BootCompletedReceiverTest` (instrumentado) |
| EC4 | Rutina activa al rebootear (>2h) → Abandoned | Iniciar rutina, esperar 3h con app cerrada | `ResumeRoutineAfterBootUseCaseTest` boundary |
| EC5 | Superposición (B dispara durante A) | Activar Mediodía + Cena con triggers cercanos en build de prueba. Forzar A=Mediodía no completada. | `OverlapHandoverTest` (unit JVM): A→Completed promueve B→Running |
| EC6 | Superposición >30 min → Lost | Setup EC5, esperar 31 min sin cerrar A | `OverlapTimeoutWorkerTest` (instrumentado) + `LoseRoutineByOverlapUseCaseTest` (unit JVM) |
| EC7 | Timeout 2h → Abandoned | Iniciar rutina, dejarla activa sin interactuar | `AbandonRoutineUseCaseTest` (unit JVM) + verificación manual con cronómetro |
| EC8 | Salir de la app durante rutina | Iniciar rutina, presionar home en paso 4, esperar 30s, volver vía notif persistente | `RoutineForegroundNotificationTest` (instrumentado) |
| EC9 | Disparo sobre lock screen | Bloquear, esperar al disparo | Verificación visual: la activity aparece sobre el lock screen |
| EC10 | Permisos denegados | Negar permisos en onboarding, intentar usar app | Verificación manual: app abre, "Ahora" muestra mensaje sin culpa |
| EC11 | Cambio de zona horaria / DST | Cambiar zona en Settings durante una rutina | Verificación manual; documentar comportamiento real |
| EC12 | Modo No molestar | Activar No molestar, disparar rutina | Verificación manual: alarma debe sonar igual (usa USAGE_ALARM) |
| EC13 | Dispositivo silenciado | Bajar volumen ringer a 0, esperar disparo | Verificación manual: vibra y pantalla completa; sonido respeta el modo silencio |
| EC14 | Llamada entrante durante rutina | Pedirle a alguien que llame durante una rutina | Verificación manual; heredado de feature 001 |
| EC15 | Tap "Cerrar" antes de 10s en pantalla "Completada" | Llegar a la pantalla, tap "Cerrar" antes del timeout | Verificación manual |
| EC16 | Caminata paso "Volver a casa" fusionado | Ejecutar Caminata, verificar que tiene 11 pasos | `RoutineSeederTest` (instrumentado): assert(caminata.steps.size == 11) |
| EC17 | Onboarding subflow HyperOS | Tap "Configurar HyperOS" → completar → back → "Continuar" | `OnboardingNavigationTest` cubre el back stack |
| EC18 | Back durante rutina activa | Iniciar rutina, presionar back | Verificación manual: rutina queda Running, notif persistente accesible; `RoutineRunActivityTest` verifica `moveTaskToBack` |
| EC19 | Timer wall-time real | Iniciar paso de 5 min, salir 1 min, volver | Verificación manual: timer en ~4 min al volver. `StepTimerRingTest` con `Clock` mockeado verifica el cálculo |
| EC20 | Todas las rutinas OFF | Desactivar las 5, abrir "Ahora" | Verificación manual: muestra mensaje "No hay rutinas activadas. Ve a Lista para activar alguna." (caso no cubierto explícito en spec — se trata como subcaso del estado C) |

## Verificación de Success Criteria

| SC | Cómo verificar |
|---|---|
| SC-001 | Cronómetro: instalar app, completar onboarding (sin contar diálogos nativos). Debe ser <90s |
| SC-002 | Cronómetro: abrir app en cualquier momento, leer la pantalla "Ahora" y responder qué toca. Debe ser <2s |
| SC-003 | 30 días de uso real con Matutina activada. Contar fallos (días en que no disparó por razones internas, excluyendo permisos revocados manualmente) |
| SC-004 | Reboot a las 02:00. Esperar hasta las 08:01. Verificar que disparó |
| SC-005 | Iniciar rutina, cerrar app, esperar 10 min, reabrir. Verificar mismo paso |
| SC-006 | Completar Matutina (12 pasos) usando solo "Ya lo hice". Verificar que es suficiente para el flujo normal |
| SC-007 | Toggle on/off Mediodía, cerrar y reabrir app. Verificar persistencia |
| SC-008 | Recorrer el día con varias rutinas activadas, verificar que "próxima" es siempre la siguiente activada (no la siguiente del catálogo) |
| SC-009 | Code review manual de todos los textos en strings.xml. Buscar "!", "fallaste", "racha", emojis, etc. Confirmar 0 violaciones |
| SC-010 | 30 días de uso real (subjetivo). Confirmar que no se necesitó tocar otra config que activar rutinas |

## Comandos para ejecutar tests automatizados

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"

./gradlew test                           # Unit tests JVM (rápido, ~10s)
./gradlew connectedAndroidTest           # Instrumented tests (lento, requiere device — destructivo en algunos escenarios)
./gradlew lint                           # Android Lint
./gradlew assembleDebug                  # Build APK
./gradlew installDebug                   # Build + install en device
```

⚠️ **`connectedAndroidTest` puede reinstalar la app y borrar el estado** (visto en feature 001). Avisar al usuario antes de ejecutarlo si tiene datos importantes en la app.

## Manual smoke test diario (rápido — 2 min)

Una vez por sesión de desarrollo:

1. Abrir app. ✅ "Ahora" carga sin crash.
2. Lista de rutinas. ✅ Las 5 aparecen.
3. Detalle de Matutina. ✅ Los 12 pasos aparecen.
4. Día completo. ✅ Solo activadas con marca de "ahora".
5. Cerrar app. Esperar al pre-aviso 10 min de la próxima rutina (si dentro de las próximas 2h). ✅ Notif aparece. Tap → abre "Ahora".

Si todos los pasos pasan: la feature está funcional.
