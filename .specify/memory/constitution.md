# Cue Constitution

Principios no negociables del proyecto Cue. Cada `/speckit-specify`, `/speckit-plan`, `/speckit-tasks` e `/speckit-implement` debe respetar este documento. Si una feature lo contradice, **se ajusta la feature, no la constitución** — salvo enmienda explícita siguiendo el proceso descrito en Governance.

## Core Principles

### I. Honestidad técnica (NON-NEGOTIABLE)
Toda afirmación verificable se verifica contra fuente autoritativa antes de citarla. APIs de Android cambian cada release — la memoria entrenada del agente puede estar atrás. Fuentes por peso: documentación oficial Android > paper revisado > libro de autor reconocido > artículo técnico identificable > web genérica. Si solo hay fuente débil, se marca "sin verificar" en el documento que use el dato.

Sycophancy es el fallo a evitar: el agente no asiente para gustar. Si una propuesta del usuario tiene evidencia contraria, se presenta con argumentos y datos, no se cede por inercia. Insistir sin dato nuevo no es evidencia. Cambio de opinión solo con argumento o verificación.

### II. Clean Architecture estricta
Tres capas con dirección única: `presentation/` → `domain/` ← `data/`. `domain/` no tiene una sola dependencia Android (sin imports `androidx.*` ni `android.*`) — su test runner es JUnit puro. `data/` implementa los contratos definidos en `domain/`. `presentation/` solo habla con casos de uso o repositorios vía interfaces.

Cualquier composable, ViewModel o pantalla que invoque directamente `AlarmManager`, `Room`, `SharedPreferences`, `PowerManager` u otra API Android low-level es un **violation crítico**. La feature debe rechazarse en code review hasta que se ruteé por la capa correspondiente.

### III. Fiabilidad de la alarma como invariante (NON-NEGOTIABLE)
La alarma **siempre** suena a la hora exacta, **siempre** en pantalla completa, **siempre** sobre lock screen apagada o cualquier otra app. Toda feature que pueda afectar este path crítico (`AlarmManager` → `BroadcastReceiver` → `ForegroundService` → `Activity`) requiere:

1. ADR en `docs/decisions/` justificando la elección técnica.
2. Verificación manual en el dispositivo target (POCO F5 / HyperOS).
3. Test instrumentado para los componentes individuales — el path completo no se puede automatizar fielmente.

Anti-patterns prohibidos sin excepción: `setExact()`, `setExactAndAllowWhileIdle()`, `set()`, `setInexactRepeating()`. Solo `setAlarmClock` (ADR-001). Sin overlay puro `TYPE_APPLICATION_OVERLAY` como mecanismo principal para mostrar la alarma. Sin FGS sin tipo explícito.

### IV. Extensibilidad del método de apagado
El `DismissMethod` (cómo se apaga la alarma) es la única abstracción que el diseño obliga desde día 1. Está modelado como `sealed interface DismissMethod` en `domain/` (ADR-010). Cualquier nuevo método (QR, problema matemático, etc.) se añade como:

1. Variante nueva en la sealed interface.
2. Rama nueva en el `when` exhaustivo de `DismissComposable`.
3. Composable nuevo que renderiza la UI específica.

**Sin tocar `AlarmRingActivity` ni `AlarmRingViewModel` principales.** Si una feature requiere cambiar la Activity para añadir un dismiss method, la feature está mal diseñada.

### V. Diagnóstico antes que parche
Frente a un bug — alarma que no suena, crash, latencia inesperada — se entiende el mecanismo antes de proponer fix. Síntoma ≠ causa. Si la causa real cae fuera del alcance pedido, se presentan tres opciones: (a) parche local con ticket de seguimiento, (b) ampliar alcance al root fix, (c) preguntar si la decisión depende de información que no tenemos. **No se multiplican parches:** dos workarounds para problemas relacionados = causa común sin atacar.

### VI. Entrega limpia
Lo que se entrega luce como si se hubiera ido directo a la solución correcta. Intentos fallidos, código reemplazado, archivos huérfanos, comentarios "por si acaso" no quedan en el árbol final. Si exploré varias rutas, expongo la final; las descartadas no se quedan como evidencia. Cada pieza tiene su sitio correcto en la estructura — sin ubicaciones temporales que sobreviven.

### VII. Disciplina portfolio sobre velocidad
Cue es proyecto personal pero apunta a portfolio. Esto significa: tests donde corresponde (UseCases puros, ViewModels con `MainDispatcherRule`, composables con `ComposeTestRule`), ADRs para decisiones no obvias, runbooks para operaciones manuales (HyperOS), código sin comentarios redundantes (solo el "por qué" no obvio). **No se acepta "funciona en happy path" como criterio de hecho.** Se piensa en condiciones límite del dominio antes de cerrar la feature.

## Technology Stack (binding)

| Componente | Versión / Decisión |
|---|---|
| Lenguaje | Kotlin 2.3.21 |
| UI | Jetpack Compose (sin XML views) |
| AGP | 9.0.1 |
| Compose BOM | 2026.05.00 |
| Material | Material 3 (del BOM) |
| Navigation | `androidx.navigation3` 1.1.0 (ADR-009) |
| DI | Hilt 2.59.2 con KSP 2.3.8 (ADR-007). Hilt 2.59 es la primera versión compatible con AGP 9 |
| Persistencia | Room 2.7.2 (ADR-008) |
| Async | Coroutines + Flow (no RxJava) |
| Audio | `android.media.MediaPlayer` con `USAGE_ALARM` (ADR-006, **prohibido ExoPlayer para ringtones**) |
| Scheduling | `AlarmManager.setAlarmClock` (ADR-001) |
| Java toolchain | 17 |
| `compileSdk` / `targetSdk` | 36 (Android 16) |
| `minSdk` | 34 (Android 14) — bumpeado de 31 en ADR-013 por uso de APIs Android 14 |
| Package | `com.tioben08.cue` |
| Cross-platform | NO (Android nativo only — sin KMP, Flutter, RN) |
| Backend | NO (sin servidor; campos `updatedAt`/`remoteId` reservados para sync futuro) |

Cualquier cambio de versión o sustitución de componente requiere ADR.

## Development Workflow

### Spec-Driven Development
Feature work va por **GitHub Spec Kit** desde `/speckit-specify`. El bootstrap inicial (este momento) NO va por SDD — es infraestructura. Pero la primera alarma funcional, el editor, los recordatorios diarios, etc., todos arrancan con `/speckit-specify`.

Flujo:
1. `/speckit-specify` — describe el qué (sin tecnología).
2. `/speckit-clarify` (opcional, recomendado) — preguntas para reducir ambigüedad.
3. `/speckit-plan` — plan técnico respetando este documento.
4. `/speckit-tasks` — descomposición en tareas atómicas verificables.
5. `/speckit-analyze` (opcional) — coherencia entre spec/plan/tasks.
6. `/speckit-implement` — ejecución por tarea.

### Verificación obligatoria por feature
1. `./gradlew assembleDebug` — debe pasar sin warnings nuevos.
2. `./gradlew test` — tests unitarios verdes.
3. Si la feature toca el path crítico de alarma: prueba manual en POCO F5 con HyperOS, documentada en `docs/runbooks/` si la prueba es no trivial.
4. Si se añade un permiso al manifest: actualizar `CLAUDE.md` (sección Permisos) y `docs/runbooks/hyperos-checklist.md` si aplica.

### Decisiones que requieren ADR
- Versionado o sustitución de componente del stack.
- API de Android en el path crítico de alarma.
- Nuevo permiso runtime sensible.
- Cualquier deviación de los principios I-VII.

ADR se escribe en `docs/decisions/NNN-titulo-kebab.md` siguiendo `000-template-adr.md`. NNN secuencial, sin huecos. Una vez aceptado, se referencia desde `CLAUDE.md` y desde código relevante.

## Governance

Esta constitución supersede prácticas locales o preferencias personales en el contexto del proyecto. Cualquier code review, plan o spec se verifica contra ella.

### Enmiendas
Para modificar un principio, agregar uno nuevo o reemplazar una decisión del Technology Stack:

1. Crear ADR en `docs/decisions/` con justificación.
2. Actualizar este documento.
3. Bumpear la versión (semver: MAJOR para cambios incompatibles con código existente, MINOR para añadir, PATCH para correcciones de redacción).
4. Actualizar `Last Amended` abajo.

### Complejidad debe justificarse
YAGNI por defecto. La única abstracción anticipada permitida sin evidencia inmediata es `DismissMethod` (principio IV) — porque el diseño del producto la obliga. Cualquier otra abstracción "por si acaso" se rechaza hasta que haya tres casos reales pidiéndola.

### Guidance file
Para guía operativa de runtime durante el desarrollo (comandos, gotchas, estado actual), ver `@CLAUDE.md` y `@docs/architecture.md`. Estos no son normativos como la constitución, pero la complementan.

**Version**: 1.0.0 | **Ratified**: 2026-05-25 | **Last Amended**: 2026-05-25
