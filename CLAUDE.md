# Cue

Sistema de alarmas Android nativo para construir hábitos. Las alarmas son el *cue* externo (en el modelo *Atomic Habits*) que dispara la acción.

## Propósito

App personal de uso diario que reemplaza una alarma genérica con un sistema configurable de recordatorios para hábitos (hidratación, comidas, sacar al perro, etc.). Cada alarma dispara una pantalla full-screen sobre cualquier app, enciende la pantalla apagada, vibra, y exige una acción explícita para apagarse. El método de apagado es **intercambiable** (botón hoy; QR, problema matemático, etc. en el futuro) — esa es la única abstracción que el diseño obliga.

NO se publica en Play Store — uso 100% personal. Aun así, la calidad del código apunta a portfolio.
Dispositivo target principal: **POCO F5 (HyperOS)**.

## Stack

| Componente | Versión |
|---|---|
| Kotlin | 2.3.21 |
| AGP | 9.0.1 |
| Compose BOM | 2026.05.00 |
| Material 3 | (del BOM) |
| Navigation | androidx.navigation3 1.1.0 |
| Java toolchain | 17 |
| `compileSdk` / `targetSdk` | 36 (Android 16) |
| `minSdk` | 34 (Android 14) — bumped 31→34 en ADR-013 |
| Package | `com.tioben08.cue` |

Dependencias añadidas tras el scaffold base: **Hilt, Room, Coroutines/Flow, KSP** (pendiente cablear).

## Estructura del proyecto

```
app/src/main/java/com/tioben08/cue/
├── presentation/    Compose screens + ViewModels (UI layer)
│   ├── alarm/       Pantallas y VM relacionadas con alarmas
│   └── theme/       Colors, Typography, Theme
├── domain/          Modelos puros, interfaces de repo, casos de uso
├── data/            Repository impl, Room, mappers, schedulers
├── di/              Módulos Hilt
└── core/            Utilidades transversales (Clock, formatters, etc.)
```

Detalle completo de arquitectura: `@docs/architecture.md`.

## Comandos

Antes de cualquier `./gradlew`, asegúrate de tener `JAVA_HOME` apuntando al JBR de Android Studio:
```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
```
(Ya está configurado persistente para el usuario por este bootstrap.)

```bash
./gradlew assembleDebug              # Build debug APK
./gradlew installDebug               # Build + install en dispositivo conectado
./gradlew test                       # Tests unitarios
./gradlew connectedAndroidTest       # Tests instrumentados (requiere device)
./gradlew lint                       # Android Lint
./gradlew :app:dependencies          # Árbol de dependencias
```

Android CLI:
```bash
android run --apks=app/build/outputs/apk/debug/app-debug.apk
android docs search "<query>"
android skills list
```

## Reglas duras de arquitectura

1. **ViewModels nunca tocan Room/Android low-level directamente.** Siempre vía `Repository` (interfaz en `domain/`, implementación en `data/`).
2. **`domain/` sin dependencias Android.** Cero imports `androidx.*` ni `android.*` — tests unitarios puros.
3. **Tres modelos separados:** dominio (puro), entity (Room), DTO (red — cuando llegue).
4. **UI lee SIEMPRE de Room vía `Flow`** (Single Source of Truth). El scheduler de `AlarmManager` se actualiza como efecto secundario del repository.
5. **Método de apagado de alarma = `sealed interface` con estrategias.** Hoy solo `ButtonDismiss`; el contrato debe permitir añadir `QrScanDismiss`, `MathProblemDismiss`, etc. sin tocar la activity ni el VM.
6. **Sin comentarios redundantes.** Solo el "por qué" no obvio.
7. **No archivos `.md` nuevos sin que se pidan.**

## Convenciones de código

- Kotlin idiomatic: `data class`, `sealed interface`, no `Object` para singletons (usar Hilt).
- Compose: composables pequeños, state hoisting, `remember` con keys correctas.
- Naming: `PascalCase` para clases/Composables, `camelCase` para funciones/props.
- Tests: `MainDispatcherRule` para coroutines en VM, `ComposeTestRule` para UI.

## Permisos del manifest (estado post feature 002)

Cableados:

- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` ✅
- `POST_NOTIFICATIONS` ✅
- `USE_FULL_SCREEN_INTENT` ✅
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` ✅
- `RECEIVE_BOOT_COMPLETED` ✅ (Feature 002)
- `WAKE_LOCK` ✅
- `SYSTEM_ALERT_WINDOW` ✅
- `VIBRATE` ✅
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` ✅
- `CAMERA` ✅ (Feature 003 — sólo requerida si el usuario activa "Requerir QR" en alguna rutina; on-demand, no en onboarding, ADR-021)

Pendientes (futuras features):
- `LOCKED_BOOT_COMPLETED` (no requiere uses-permission; el receiver lo declara con `directBootAware=true`)
- `READ_MEDIA_AUDIO` (selección de MP3 propios como tono — feature posterior)

## Específico HyperOS / Xiaomi

POCO F5 corre HyperOS, el OEM Android más agresivo matando background work. Sin onboarding manual, las alarmas **no van a sonar**. Ver `@docs/runbooks/hyperos-checklist.md` para la lista de toggles obligatorios que el usuario debe activar manualmente (Autostart, sin restricciones de batería, mostrar en lock screen, ventanas emergentes en background, notificaciones de pantalla completa).

## Gotchas conocidos

- **Verifica APIs de Jetpack/Compose contra developer.android.com antes de usar.** Mi memoria de entrenamiento puede estar atrás.
- **Ringtones del sistema (Android 15+):** usar `MediaPlayer`, NO ExoPlayer. ExoPlayer falla con `FileNotFoundException: Direct file access no longer supported` al leer `content://media/internal/audio/...`. AOSP DeskClock usa MediaPlayer.
- **`setAlarmClock()` no `setExact()`:** la primera es la única API que sale de Doze sin throttle.
- **PendingIntent BAL (Android 15+):** opt-in explícito con `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` en cada PendingIntent que abra Activity desde background.
- **Trabajos pre-unlock:** Room en `createDeviceProtectedStorageContext()` + receiver `directBootAware=true`.

## Spec-Driven Development (SDD)

Este proyecto usa **GitHub Spec Kit** para feature work. Slash commands disponibles:

- `/speckit-constitution` — principios no negociables (ya escrito en `.specify/memory/constitution.md`)
- `/speckit-specify` — describir feature
- `/speckit-clarify` — preguntas para reducir ambigüedad (opcional, recomendado)
- `/speckit-plan` — plan técnico
- `/speckit-tasks` — descomposición en tareas
- `/speckit-analyze` — verificación de coherencia spec/plan/tasks (opcional)
- `/speckit-implement` — ejecutar

El bootstrap inicial NO va por SDD (es infraestructura). Las features (alarma core, recordatorios, etc.) SÍ.

### Modo SDD guiado

Comportamiento por defecto cuando el usuario describa una feature, cambio no trivial, o nuevo requisito:

1. Proponer el comando `/speckit-*` correspondiente y los datos de entrada interpretados.
2. Confirmar con el usuario antes de lanzarlo.
3. Tras ejecutar, mostrar el artefacto generado y proponer el siguiente paso.
4. **El usuario nunca tiene que recordar los comandos `/speckit-*`** — yo orquesto.
5. Una feature por flujo completo. No mezclar features en paralelo en el mismo flow.

El usuario puede saltarse fases explícitamente ("salta clarify, dale plan") y obedezco. Default = guiado. Override = explícito tuyo.

## Skills oficiales de Google instaladas

En `.claude/skills/`:

- `edge-to-edge` — UI edge-to-edge (insets, status bar transparente)
- `navigation-3` — navegación con androidx.navigation3
- `testing-setup` — buenas prácticas de tests

Además, `.claude/skills/speckit-*` (instaladas por Spec Kit).

## Tareas de cierre de sesión

Cuando termines esta sesión, renombra la carpeta del proyecto para que coincida con el nombre real:

```powershell
Rename-Item C:\Users\jdoba\Documents\Proyectos\30DaysTo C:\Users\jdoba\Documents\Proyectos\Cue
Rename-Item "$env:USERPROFILE\.claude\projects\C--Users-jdoba-Documents-Proyectos-30DaysTo" "$env:USERPROFILE\.claude\projects\C--Users-jdoba-Documents-Proyectos-Cue"
```

(El nombre `30DaysTo` es un placeholder de cuando arrancó la sesión; el proyecto real se llama Cue.)

## Documentos relacionados

- `@docs/architecture.md` — arquitectura completa
- `@docs/decisions/` — ADRs explicando cada decisión técnica
- `@docs/runbooks/` — guías operativas (incluye `hyperos-checklist.md`)
- `@.specify/memory/constitution.md` — constitution del proyecto (Spec Kit)

<!-- SPECKIT START -->
Active plan: `@specs/004-wake-up-alarm/plan.md`
<!-- SPECKIT END -->
