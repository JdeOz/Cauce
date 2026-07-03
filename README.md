<div align="center">

# Cauce

**Sistema de alarmas Android para construir hábitos.**
Cada alarma es un *cue* externo que fuerza acción sobre cualquier app, cualquier lock screen, cualquier pantalla apagada.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose-BOM_2026.05-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![minSdk](https://img.shields.io/badge/minSdk-34-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/14)
[![Status](https://img.shields.io/badge/status-personal_use-orange)](#estado-del-proyecto)
[![Built with](https://img.shields.io/badge/Built_with-Claude_Code-D97757?logo=anthropic&logoColor=white)](https://claude.com/claude-code)

![Hero](docs/screenshots/hero.png)

</div>

---

## Índice

- [¿Qué es esto?](#qué-es-esto)
- [Doble propósito](#doble-propósito-app-real--vitrina-de-sdd)
- [Capturas](#capturas)
- [Diseño de producto](#diseño-de-producto)
- [Stack técnico](#stack-técnico)
- [Arquitectura](#arquitectura)
- [Proceso: Spec-Driven Development con IA](#proceso-spec-driven-development-con-ia)
- [Decisiones documentadas (ADRs)](#decisiones-documentadas-adrs)
- [Cómo correrlo](#cómo-correrlo)
- [Estado del proyecto](#estado-del-proyecto)
- [HyperOS quirks](#hyperos-quirks)
- [Colofón](#colofón)

---

## ¿Qué es esto?

Cauce es una app Android de uso personal que reemplaza la alarma genérica del sistema con un motor de recordatorios pensado para **construir hábitos**. La premisa viene del modelo de *Atomic Habits* (James Clear) y del trabajo académico sobre formación de rutinas (Wood & Rünger, 2016): un hábito necesita un *cue* consistente para dispararse. Cauce genera ese *cue* de forma externa — imposible de ignorar por descuido — para las rutinas que uno quiere consolidar (hidratación, ejercicio, sacar al perro, dormir, despertarse).

Características clave:

- **Alarma real, no notificación.** Suena sobre cualquier app, sobre el lock screen apagado, sobre cualquier estado del sistema. Full-screen intent + foreground service + wake lock.
- **Método de apagado intercambiable.** Botón, QR físico, y espacio abierto para más (problema matemático, ubicación GPS, etc.) sin tocar el motor.
- **Despertador en 2 etapas** con base científica en *sleep inertia* (Hilditch et al., 2017): un cue suave inicial + una alarma exigente 15 minutos después.
- **Anti-skip.** Cerrar la notificación, cerrar la activity, reiniciar el teléfono — la alarma sobrevive todo eso. Diseñado contra el OEM Android más agresivo matando background work: **HyperOS de Xiaomi**.
- **100% offline.** Sin cuentas, sin sincronización, sin telemetría. Los datos viven en Room local.

No se publica en Play Store — uso 100% personal. Aun así, la calidad del código y el proceso apuntan a **portfolio-grade**.

---

## Doble propósito: app real + vitrina de SDD

Este proyecto persigue dos objetivos que se refuerzan:

### 1. Resolver un problema personal real

La alarma genérica es insuficiente para consolidar hábitos porque:
- Se apaga con demasiada facilidad (swipe medio dormido).
- No sobrevive a un OEM agresivo (Xiaomi/HyperOS mata FGS sin whitelist).
- No permite lógica compuesta (múltiples cues coordinados, dismiss methods distintos, superposición).

Cauce resuelve esos tres frentes.

### 2. Vitrina de **Spec-Driven Development** con IA

Todo el trabajo de features en este repo se conduce con **[GitHub Spec Kit](https://github.com/github/spec-kit)** orquestado por **[Claude Code](https://claude.com/claude-code)**. El flujo es explícito y trazable:

```
constitution  →  specify  →  clarify  →  plan  →  tasks  →  analyze  →  implement
```

Los artefactos (`specs/`, `docs/decisions/`, `docs/research/`, `.specify/memory/constitution.md`) son consultables y **reales** — no son documentos de venta escritos a posteriori, son la fuente que dirigió la implementación.

El proyecto documenta también las **decisiones no obvias** con las que se choca al aplicar SDD sobre Android en 2026: cuándo skipear una fase, cómo cerrar bugs sin reescribir la spec, qué grado de research empírico añade valor real (spoiler: para el despertador, un workflow adversarial de **109 agentes verificó 18 claims sobre ciencia de hábitos** contra papers primarios).

---

## Capturas

Todas las capturas son reales, tomadas del dispositivo objetivo (POCO F5 / HyperOS).

| Home con despertador activo | Configurar despertador | Registrar QR de apagado |
|:---:|:---:|:---:|
| ![Home](docs/screenshots/01-home.png) | ![Config](docs/screenshots/02-wakeup-config.png) | ![QR](docs/screenshots/08-qr-register.png) |
| Tarjeta del despertador arriba (15:23 → 15:38 con QR), rutinas planificadas del día abajo. | Time picker + preview de la etapa 2 calculada (`hora + 15 min`). | Scanner en vivo — cualquier QR sirve como llave. Solo ese código apagará la alarma. |

| Rutina en curso | Etapa 1 del despertador | Etapa 2 con QR |
|:---:|:---:|:---:|
| ![Routine](docs/screenshots/03-routine-run.png) | ![Stage 1](docs/screenshots/04-stage-one.png) | ![Stage 2](docs/screenshots/05-stage-two-qr.png) |
| RoutineRunActivity full-screen, progreso segmentado, timer circular por paso. | Alarma suave con botón "Apagar" gigante — sin snooze, sin dismiss trickery. | Preview de cámara para escanear el QR físico. Fallback de emergencia tras 60s. |

<div align="center">

**Notif persistente del foreground service** — se mantiene visible mientras la rutina esté activa:

<img src="docs/screenshots/10-notif-sticky.png" alt="Notif persistente" width="300" />

</div>

---

## Diseño de producto

### Modelo mental: hábito = cue + rutina + recompensa

El proyecto no persigue "otra app de tareas". Se ancla en la teoría de formación de hábitos:

- **Wendy Wood (USC)** — *Good Habits, Bad Habits* (2019) y sus papers desde 2007 sobre *context cuing*: los hábitos se consolidan cuando el contexto (hora, lugar, señal externa) dispara la acción de forma **automática**. Cauce se posiciona como ese contexto externo consistente.
- **Peter Gollwitzer** — *Implementation Intentions* (1999–2006): las intenciones formuladas como "cuando X, entonces Y" tienen ~2× más probabilidad de traducirse en acción que las intenciones vagas ("voy a hacer más ejercicio"). Cada rutina de Cauce **es** una implementation intention en código.
- **Karin Hilditch** — *A review of short naps and sleep inertia* (2017): el despertar abrupto en pleno sueño profundo produce inercia de 20–30 minutos. Un cue suave inicial + alarma exigente 15 minutos después es dominante como estrategia para "salir de la cama".

Estas tres referencias no son adorno: dirigieron decisiones de producto documentadas en `docs/research/habit-science-findings.md` (18 claims verificadas adversarialmente con 3-vote).

### Despertador en 2 etapas

El despertador es el flujo estrella. Modelo:

1. **Etapa 1** (hora configurada): sonido + vibración + pantalla full-screen con un botón grande "Apagar". Base científica: interrumpir el ciclo sin exigir cognición inmediata (Hilditch, 2017).
2. **Etapa 2** (hora + gap, típicamente 15 min): la alarma **exigente**. Solo se apaga escaneando un QR físico que el usuario configuró previamente (papelito en la nevera, en el baño, etc.). Fuerza levantarse.
3. **Sin snooze.** El diseño es deliberadamente anti-comodidad — la constitución del proyecto lo hace explícito.

### QR dismiss

El método QR (feature 003) implementa el principio de "salir del contexto de la cama". El QR se registra una vez desde la app y se pega físicamente donde el usuario quiere terminar (cocina, baño, sala). Para apagar la alarma hay que estar frente a ese objeto físico.

Extensible: el dominio modela `DismissMethod` como `sealed interface` — añadir un método (matemática, GPS, sensores) es una variante nueva sin tocar el motor de la alarma.

### Anti-skip

Cerrar la notificación, cerrar la activity, matar el proceso, reiniciar el teléfono — cada uno es un vector de skip. Cauce los cierra todos:

- La notificación es sticky con `setOngoing(true) + setAutoCancel(false)`.
- La activity full-screen se relanza sola si el usuario intenta minimizarla y la alarma sigue sonando (`installAntiSkipReLaunch()`).
- El proceso reprograma alarmas en `onCreate` de forma idempotente (Bug 5 en Phase 7).
- El `BootCompletedReceiver` sobrevive reboots (`RECEIVE_BOOT_COMPLETED` + `directBootAware`).
- Si aún así el usuario cierra todo, un **banner rojo en NowScreen** ("Alarma sonando — toca para volver") es la salvaguarda final.

---

## Stack técnico

| Área | Tecnología | Versión |
|---|---|---|
| Lenguaje | Kotlin | 2.3.21 |
| Build | Android Gradle Plugin | 9.0.1 |
| UI | Jetpack Compose (BOM) | 2026.05.00 |
| Nav | androidx.navigation3 | 1.1.0 |
| DI | Hilt | 2.59.2 |
| Persistencia | Room | 2.7.2 |
| Scanner QR | CameraX + ML Kit Barcode (offline) | 1.6.1 / 17.3.0 |
| Async | Coroutines + Flow | — |
| KSP | Kotlin Symbol Processing | del BOM |
| Toolchain | Java | 17 |
| `compileSdk` / `targetSdk` | Android 16 | 36 |
| `minSdk` | Android 14 | 34 |

Los tests son **JVM puros** para el dominio (Constitución VII). Instrumentados solo para lo que no puede simularse: migraciones Room y trabajos pre-unlock.

---

## Arquitectura

Clean Architecture estricta, tres capas con dirección única de dependencia:

```
    presentation/                    (Compose + ViewModels + activities)
         │
         ▼ (via casos de uso o Repository interfaces)
      domain/                        (modelos puros, sealed interfaces, use cases)
         ▲
         │ (implementa contratos de domain)
       data/                         (Room, AlarmManager, MediaPlayer, mappers)
```

- **`domain/` no tiene una sola dependencia Android.** Cero imports `androidx.*` ni `android.*`. Test runner: JUnit puro (Constitución II).
- **`presentation/` nunca toca APIs low-level.** Un composable o VM que llame `AlarmManager` directo es rechazo automático en review.
- **Tres modelos separados:** dominio (puro), entity (Room), UI state (Compose). Mappers explícitos entre capas.
- **UI lee siempre de Room vía `Flow`** (Single Source of Truth). `AlarmManager` se actualiza como efecto secundario del repository, nunca al revés.

Detalle completo en [`docs/architecture.md`](docs/architecture.md).

---

## Proceso: Spec-Driven Development con IA

Este es el diferenciador que hace al proyecto interesante como pieza de portfolio.

### El flujo

Cada feature no trivial pasa por el pipeline completo de **[GitHub Spec Kit](https://github.com/github/spec-kit)** orquestado con **Claude Code**:

| Fase | Comando | Artefacto | Rol |
|---|---|---|---|
| 1. Principios | `/speckit-constitution` | `.specify/memory/constitution.md` | Reglas no negociables del proyecto |
| 2. Descripción | `/speckit-specify` | `specs/NNN-name/spec.md` | Qué se quiere y por qué |
| 3. Preguntas | `/speckit-clarify` | (dentro del spec) | Reducir ambigüedad antes de plan |
| 4. Plan técnico | `/speckit-plan` | `specs/NNN-name/plan.md` | Cómo, con qué, con qué trade-offs |
| 5. Descomposición | `/speckit-tasks` | `specs/NNN-name/tasks.md` | Tareas ejecutables ordenadas por dependencia |
| 6. Verificación | `/speckit-analyze` | (feedback en línea) | Coherencia entre spec / plan / tasks |
| 7. Ejecución | `/speckit-implement` | commits | Trabajo real sobre el árbol |

### Los artefactos son la fuente de verdad

Todo lo que ves en `specs/`, `docs/decisions/`, `docs/research/` **existía antes que el código** que lo implementa. No son documentos de venta escritos a posteriori. Se pueden auditar contra los commits:

- `specs/003-qr-dismiss/spec.md` fue commiteado antes que `feat(003): Phase 3 US1`.
- `docs/decisions/022-wake-up-alarm-two-stage.md` justifica la elección técnica **antes** de que la implementación empiece.
- `docs/research/habit-science-findings.md` respalda las asunciones de producto con papers verificados.

### Ejemplo concreto: feature 004 (despertador)

El despertador ilustra la disciplina del flujo:

1. **`/speckit-specify`** — descripción del problema (alarma genérica no me saca de la cama).
2. **Research adversarial** — workflow paralelo con 109 sub-agentes de Claude Code, 3-vote adversarial de 18 claims. Resultado en `docs/research/habit-science-findings.md`: sleep inertia validada con Hilditch (2017), context cuing con Wood (2007/2024), gap de 15 min como decision informada, no arbitraria.
3. **`/speckit-plan`** — plan técnico con reuso máximo de feature 003 (QR dismiss ya escrito).
4. **`/speckit-tasks`** — 45 tareas ordenadas por dependencia (Phase 1 setup → Foundational → US1 → US2 → US3 → Polish).
5. **`/speckit-implement`** — cuatro commits enlazados a las fases.
6. **Validación manual en POCO F5** — Constitución III lo hace bloqueante para merge.
7. **5 bugs descubiertos → Phase 7** — anti-skip / persistencia (todos code-complete, validación device pendiente).

Cada paso queda escrito y consultable. El proceso mismo es el output.

### La constitución del proyecto

Cinco principios no negociables que aplican a cada feature (extracto de [`.specify/memory/constitution.md`](.specify/memory/constitution.md)):

1. **Honestidad técnica** — verificar APIs contra fuentes autoritativas, no confiar en memoria del modelo.
2. **Clean Architecture estricta** — dominio sin dependencias Android.
3. **Fiabilidad de la alarma como invariante** — solo `setAlarmClock`, verificación manual obligatoria antes de merge.
4. **Extensibilidad del método de apagado** — `DismissMethod` como sealed interface desde día 1.
5. **Diagnóstico antes que parche** — no multiplicar workarounds.

---

## Decisiones documentadas (ADRs)

Cada elección técnica no trivial vive en `docs/decisions/` como Architecture Decision Record. Extracto:

| ADR | Título | Por qué existe |
|---|---|---|
| [001](docs/decisions/001-scheduling-setalarmclock.md) | `setAlarmClock` como única API de scheduling | Es la única API que sale de Doze sin throttle |
| [002](docs/decisions/002-foreground-service-systemexempted.md) | FGS tipo `SYSTEM_EXEMPTED` | Requerido para full-screen desde background en Android 14+ |
| [005](docs/decisions/005-pendingintent-bal-opt-in.md) | BAL opt-in en PendingIntent | Android 15 introdujo BAL_BLOCK — opt-in explícito |
| [006](docs/decisions/006-audio-usage-alarm-mediaplayer.md) | MediaPlayer, no ExoPlayer | ExoPlayer falla con `content://media/internal/audio/...` en Android 15+ |
| [010](docs/decisions/010-dismiss-method-sealed-interface.md) | `DismissMethod` como sealed interface | Extensión sin tocar activity ni VM |
| [013](docs/decisions/013-minsdk-bump-to-34.md) | `minSdk` 31 → 34 | APIs de scheduling exactas requieren 34+ |
| [020](docs/decisions/020-qr-scanner-mlkit-camerax.md) | CameraX + ML Kit para QR | Offline, bundled, sin dependencia Play Services |
| [022](docs/decisions/022-wake-up-alarm-two-stage.md) | Despertador en 2 etapas | Sleep inertia respaldada por Hilditch (2017) |

Lista completa: [`docs/decisions/`](docs/decisions/).

---

## Cómo correrlo

**Requisitos:**
- JDK 17 (o el JBR que viene con Android Studio Ladybug+).
- Android Studio Ladybug Feature Drop o superior.
- Un dispositivo físico o emulador con Android 14+ (`minSdk` 34).
- Recomendado: **POCO F5 con HyperOS** — es el device target y donde se validan los quirks del OEM.

**Setup:**

```powershell
# Windows / PowerShell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
```

**Comandos:**

```bash
./gradlew assembleDebug              # Build APK debug
./gradlew installDebug               # Build + instalar en device conectado
./gradlew test                       # Tests unitarios JVM
./gradlew connectedAndroidTest       # Tests instrumentados (requiere device)
./gradlew lint                       # Android Lint
```

**Dispositivo HyperOS (paso obligatorio):**

Sin la lista de toggles manuales, las alarmas **no van a sonar** — HyperOS mata background work agresivamente. Ver [`docs/runbooks/hyperos-checklist.md`](docs/runbooks/hyperos-checklist.md) para la lista exacta (Autostart, sin restricciones de batería, mostrar en lock screen, notificaciones de pantalla completa, etc.).

---

## Estado del proyecto

| Feature | Estado | Comentario |
|---|---|---|
| **001** — Alarma básica | ✅ Shipped | Motor de scheduling + full-screen |
| **002** — Rutinas guiadas | ✅ Shipped | 5 rutinas hardcoded seed + FGS con timer por paso |
| **003** — QR dismiss | ✅ Shipped | CameraX + ML Kit offline + fallback emergencia |
| **004** — Despertador en 2 etapas | 🟡 Code-complete | Phase 7 (anti-skip / persistencia) pendiente validación manual en device |
| **005** — Rutinas con disciplina | 📋 Planeada | Anti-skip UI de rutinas, timers por paso con confirmación |
| **Onboarding realista** | 📋 Planeada | "Los hábitos toman 60+ días" (Singh, 2024) |

Branch activa: `004-wake-up-alarm`. Ver [`docs/session-state.md`](docs/session-state.md) para el snapshot detallado del handoff entre sesiones.

---

## HyperOS quirks

El POCO F5 corre HyperOS (fork agresivo de MIUI). Toda la app fue diseñada contra sus quirks conocidos:

- **BAL_BLOCK strict** — Android 15+ + HyperOS bloquean `startActivity` desde background sin opt-in. Cauce usa `ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED` en cada PendingIntent (ADR-005).
- **Swipe-to-dismiss en notif FGS** — HyperOS permite swipear notificaciones de FGS aunque tengan `setOngoing(true)`. Fallback: banner in-app en NowScreen.
- **`adb shell input tap` bloqueado** — HyperOS requiere `INJECT_EVENTS` para inyectar toques por adb. Testing manual solo.
- **`INSTALL_FAILED_USER_RESTRICTED`** — hay que habilitar "Instalar apps por USB" en Ajustes de desarrollador antes de `adb install`.
- **Room en `createDeviceProtectedStorageContext()`** — para que el `BootCompletedReceiver` funcione pre-unlock (ADR-004).

Documento operativo con la checklist de toggles del sistema: [`docs/runbooks/hyperos-checklist.md`](docs/runbooks/hyperos-checklist.md).

---

## Estructura del repo

```
30DaysTo/
├─ app/                              APK — todo el código Android
│  └─ src/main/java/com/tioben08/cue/
│     ├─ presentation/               Compose screens + ViewModels
│     ├─ domain/                     Modelos puros + interfaces + use cases
│     ├─ data/                       Room + AlarmManager + rings + schedulers
│     ├─ di/                         Módulos Hilt
│     └─ core/                       Utilidades transversales
├─ specs/                            Specs de features (Spec Kit)
│  ├─ 001-basic-alarm/
│  ├─ 002-rutinas-guiadas/
│  ├─ 003-qr-dismiss/
│  └─ 004-wake-up-alarm/
├─ docs/
│  ├─ architecture.md                Detalle de arquitectura
│  ├─ decisions/                     ADRs 000–022
│  ├─ research/                      Findings verificados (habit science)
│  ├─ runbooks/                      Operativos (HyperOS checklist, wake-up manual)
│  ├─ screenshots/                   Capturas para este README
│  └─ session-state.md               Handoff detallado entre sesiones IA
└─ .specify/                         Configuración de Spec Kit + constitution
```

---

## Colofón

**Autor:** Juan Diego Obando ([@tioben08](https://github.com/tioben08))
**Método:** Spec-Driven Development ([GitHub Spec Kit](https://github.com/github/spec-kit)) orquestado con [Claude Code](https://claude.com/claude-code) de [Anthropic](https://www.anthropic.com).
**Licencia:** uso personal, no se publica en Play Store.

El repo es un **experimento vivo** sobre cómo un ingeniero puede colaborar con IA en un flujo disciplinado: specs escritas antes que código, decisiones documentadas antes que implementadas, research verificado antes que citado. La app funciona todos los días en un POCO F5 — el proceso es el output tanto como el APK.
