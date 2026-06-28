# Research: QR Dismiss

**Phase**: 0 (Outline & Research)
**Date**: 2026-06-26
**Source**: derivado del `plan.md` de esta feature

## Decisión 1: Librería de escaneo de QR

### Decision

**ML Kit Barcode Scanning bundled (`com.google.mlkit:barcode-scanning`) + CameraX.**

### Rationale

1. **On-device, sin red** — alineado con la regla "sin backend" de la constitution (Technology Stack table: "Backend NO"). ML Kit corre 100% local; CameraX no requiere servicios remotos.
2. **Soporte oficial Google** para Android 14+ (target del proyecto). Mantenimiento activo y compatibilidad con CameraX garantizada por integración entre ambos productos del mismo team.
3. **Tamaño aceptable**: la variante bundled añade ~2.4 MB al APK. Para un proyecto de uso personal sin restricciones de tamaño, irrelevante. La alternativa `barcode-scanning-com` con descarga vía Play Services agrega 0 MB pero requiere disponibilidad de Google Play y descarga de modelo en primer uso (latencia inicial + dependencia adicional). Bundled gana en simplicidad y robustez offline.
4. **Latencia típica**: ML Kit en Snapdragon 7+ (POCO F5) decodifica QR estándar en < 200 ms. Cumple con la meta de 500 ms del plan.
5. **CameraX** es la API recomendada por Google para apps Compose modernas. Tiene `ImageAnalysis` use case que se integra directamente con ML Kit (pasas el `ImageProxy` al detector). PreviewView se embebe en Compose vía `AndroidView` — patrón estándar y bien documentado.

### Alternatives considered

| Opción | Por qué se descartó |
|---|---|
| **ZXing-android-embedded** | Librería más antigua, mantenida pero menos activa que ML Kit. API más verbosa. Sin integración nativa con CameraX (requiere wiring manual o el `journeyapps/zxing-android-embedded` que trae su propia Activity, lo cual choca con renderizar dentro de Compose). |
| **ML Kit `barcode-scanning-com` (Play Services)** | 0 MB inicial pero requiere Play Services y descarga dinámica al primer uso. Latencia inicial impredecible. Falla si el dispositivo no tiene Google Play (no esperado en POCO F5, pero la versión bundled es más robusta sin coste real). |
| **Camera2 API directa** | API low-level, mucho más boilerplate. CameraX abstrae lifecycle, rotación, selección de cámara, configuración de imagen. Sin justificación para descender a Camera2. |
| **Implementación propia con OpenCV** | Overkill total. OpenCV añade ~30 MB al APK. ML Kit es estrictamente superior para este caso. |

### Versiones a fijar (verificar en research final antes de tasks)

- `androidx.camera:camera-camera2:1.x.x` — versión estable más reciente compatible con compileSdk 36
- `androidx.camera:camera-lifecycle:1.x.x`
- `androidx.camera:camera-view:1.x.x`
- `com.google.mlkit:barcode-scanning:17.x.x` — versión estable bundled

**Pendiente para Phase 0 final**: confirmar versiones exactas contra `developer.android.com/jetpack/androidx/releases/camera` y `developers.google.com/ml-kit/vision/barcode-scanning/android` al momento de añadir a `app/build.gradle.kts` durante implement. Mejor verificar entonces (versiones actualizadas) que fijar ahora y desactualizar.

### Trade-offs aceptados

- **+2.4 MB APK**: irrelevante para proyecto personal.
- **Lock-in con Google ML Kit**: si Google deprecara la librería, habría que migrar a ZXing. Riesgo bajo dado el roadmap público de Google.
- **Modelo bundled vs dinámico**: bundled escoge robustez sobre tamaño. Reversible si en el futuro el tamaño importa.

---

## Decisión 2: Estrategia del permiso de cámara

### Decision

**On-demand al activar el toggle "Requerir QR" por primera vez en cualquier rutina.** Confirmado en clarificación. NO añadir slide al onboarding.

### Rationale

1. **Principio de mínimo permiso**: usuarios que nunca opten in al QR no deben tener que conceder cámara. Reduce fricción de instalación inicial.
2. **Mejor contexto al pedirlo**: pedir el permiso en el momento exacto en que el usuario activó el toggle es más comprensible que pedirlo abstracto en el onboarding ("¿por qué la app de alarmas quiere mi cámara?").
3. **Coherente con el patrón Android moderno**: `ActivityResultContracts.RequestPermission` invocado desde el `RoutineDetailScreen` cuando el usuario tappea el toggle.
4. **No bloquea el path crítico de alarma**: una rutina sin QR sigue funcionando aunque la cámara esté denegada. Solo las rutinas con QR activado dependen del permiso, y el flujo de FR-016 maneja revocación posterior.

### Alternatives considered

| Opción | Por qué se descartó |
|---|---|
| **Pedir en onboarding inicial** (junto con notificaciones, HyperOS) | Todos los usuarios concederían cámara aunque nunca usen QR. Contraintuitivo para un "app de alarmas". Aumenta probabilidad de denegación en bloque por percepción de exceso de permisos. |
| **Pedir cuando suene el cue por primera vez** | Riesgo: usuario medio dormido, deniega por reflejo, queda atrapado con cue sonando sin opción de escanear. Mala UX y rompe el incentivo. |
| **Pedir en una pantalla de configuración global de "Settings"** | Crea una pantalla extra que no existe hoy y no es necesaria — el detalle de cada rutina ya tiene el toggle, el contexto correcto. |

### Implicaciones técnicas

- Añadir `<uses-permission android:name="android.permission.CAMERA" />` al `AndroidManifest.xml`.
- Wrapper `CameraPermissionChecker` en `data/permissions/` análogo a los existentes (`AndroidPermissionVerifier`). El usuario ya tiene infraestructura de permisos crítica/non-crítica en `MissingPermission` enum — la cámara entra como permiso de feature (no crítico para el funcionamiento global de la app), por lo cual NO se agrega a `MissingPermission`. Vive como `CameraPermissionChecker` independiente que `RoutineDetailViewModel` consulta puntualmente.

### Documentado en

ADR-019 a crear en `docs/decisions/`.

---

## Decisión 3: Preview de cámara en Compose

### Decision

**`AndroidView` envolviendo `androidx.camera.view.PreviewView`.**

### Rationale

- Patrón oficial recomendado por Google (Compose + CameraX guide).
- `PreviewView` maneja internamente el `SurfaceView`/`TextureView` óptimo según hardware.
- Compose `AndroidView` es la vía estándar para incrustar Views Android cuando no existe equivalente Compose puro.
- Sin alternativas reales en Compose puro hoy — la propia documentación de Jetpack recomienda este patrón.

### Alternatives considered

- **`ComposePreview` experimental de CameraX**: existe en ciertas builds preview pero no es API estable. Descartado por estabilidad.

---

## Decisión 4: Cuándo se ejecuta el `ImageAnalysis` (cuándo se decodifica)

### Decision

**`ImageAnalysis` activo SOLO mientras el cue está sonando y la pantalla del visor está visible (`Lifecycle.State.STARTED`+).** Se vincula al `LifecycleOwner` de la activity vía `cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)`. Cuando la pantalla minimiza (back → moveTaskToBack) o el usuario completa la rutina, el lifecycle pasa a STOPPED y CameraX libera la cámara automáticamente.

### Rationale

- Privacy by default: la cámara no está abierta cuando no hace falta.
- Sin gestión manual de release — CameraX lo hace por lifecycle.
- Consumo de batería mínimo: solo activa durante el cue.

### Alternatives considered

- **Cámara siempre activa mientras la app esté abierta**: pésimo para batería y privacy. Descartado.
- **Decodificación bajo demanda al pulsar un botón "escanear"**: añade fricción innecesaria — el usuario ya tiene la cámara apuntada al QR.

---

## Decisión 5: Persistencia del payload del QR

### Decision

**Texto plano en `routines.qr_payload TEXT?` (Room).** Sin hash, sin cifrado, sin truncamiento.

### Rationale

- El payload de un QR no es un secreto (modelo de amenaza: el atacante físicamente accede al QR — ya rompió el sistema). Cifrar no aporta.
- Hash unidireccional impediría inspeccionar el contenido para debug ("¿qué QR registré?"). El usuario es el único dueño del dispositivo; ver el payload sin masquerar es legítimo.
- Exact-match byte-for-byte es trivial sobre String — no requiere normalización. Caso edge: si el QR codifica una URL larga, se guarda completa (sin restricción de longitud Room/SQLite).
- Truncar perdería precisión: dos QRs cuyo prefijo coincida (`https://example.com/a` vs `https://example.com/b` con sufijos pesados) podrían colisionar tras truncamiento.

### Alternatives considered

| Opción | Por qué se descartó |
|---|---|
| **Hash SHA-256 del payload** | Impide debug. Sin beneficio de seguridad (el QR físico es el "secreto"). |
| **Cifrado con KeyStore** | Overkill. El payload no es PII ni credencial. |
| **Truncar a 256 chars** | Riesgo de colisiones. SQLite no tiene problema con TEXT largo. |

---

## Decisión 6: Manejo del flag "apagado en emergencia" en el historial

### Decision

**Nueva columna `emergency_dismiss INTEGER NOT NULL DEFAULT 0` en `routine_executions`.** Bool persistido. Visible en futuros stats / historial de la rutina (no en esta feature, pero el dato queda disponible).

### Rationale

- FR-018 lo exige: la ejecución debe quedar marcada para distinguir "completó con QR" de "se rindió en emergencia".
- Aditivo, default 0 → migración segura para ejecuciones históricas.
- Permite que SC-003 (uso del botón de emergencia < 10% de los apagados) sea verificable cuando el historial se exponga en UI.

### Alternatives considered

- **Evento aparte en una tabla `routine_events`**: overkill, no hay otros eventos análogos hoy.
- **No persistir, solo log**: pierde el dato para SC-003. No.

---

## Decisión 7: Estructura del `QrScanner` interface

### Decision

```kotlin
// domain/qr/QrScanner.kt
interface QrScanner {
    fun observe(): Flow<ScanResult>
}

// domain/qr/ScanResult.kt
sealed interface ScanResult {
    data class Ok(val payload: String) : ScanResult
    data class Error(val cause: ErrorCause) : ScanResult
    enum class ErrorCause { CAMERA_UNAVAILABLE, PERMISSION_DENIED, DECODE_FAILED }
}
```

El composable consume el Flow, compara cada `Ok.payload` contra el `expectedPayload` y llama `onMatch()` cuando coincide.

### Rationale

- Flow es la abstracción natural para un stream continuo de detecciones — encaja con la suscripción/cancelación por lifecycle.
- Sealed `ScanResult` permite manejar errores explícitamente sin excepciones — alineado con el principio del proyecto de no usar exceptions de control flow.
- El composable es agnóstico a ML Kit / CameraX — solo conoce `QrScanner` (interface en `domain/`). Hilt inyecta la impl Android.

### Alternatives considered

- **Callback (`fun start(onResult: (String) -> Unit)`)** — más imperativo, menos componible con coroutines.
- **Devolver solo `String` y lanzar excepción en error** — viola "sin exceptions de control flow".

---

## Decisión 8: Refactor de `ButtonDismiss` a su propio composable

### Decision

**Si el `ButtonDismissComposable` aún no existe como entidad separada en `presentation/routine/run/dismiss/`, se crea AHORA como parte del prep para esta feature** — extrayéndolo del `RoutineRunScreen` actual sin cambiar su comportamiento. El `DismissComposable` queda como el punto de despacho:

```kotlin
@Composable
fun DismissComposable(method: DismissMethod, onDismissed: () -> Unit) {
    when (method) {
        is ButtonDismiss -> ButtonDismissComposable(onDismissed)
        is QrScanDismiss -> QrDismissComposable(method.expectedPayload, onDismissed)
    }
}
```

### Rationale

- Cumple Principio IV literal: la lógica del dismiss no vive en `RoutineRunActivity` ni `RoutineRunViewModel`. Vive en composables especializados que se despachan por `when` exhaustivo.
- Mañana añadir `MathProblemDismiss` o `ShakeDismiss` será una rama más, sin tocar lo demás.
- El refactor es minúsculo (mover ~15 líneas de UI a un composable nuevo) y se hace en la misma feature que añade el segundo caso real — momento natural para verificar que la abstracción funciona.

### Alternatives considered

- **Dejar el botón inline en `RoutineRunScreen` y añadir `if (requiresQr) QrDismissComposable else <botón>`**: viola el principio. Cada nuevo método requeriría un `if`/`when` directo en el screen principal.

---

## Verificaciones obligatorias antes de Phase 1 (Principio I — Honestidad)

- [ ] **CameraX versión estable más reciente** verificada contra `developer.android.com/jetpack/androidx/releases/camera` al momento de actualizar `gradle/libs.versions.toml`.
- [ ] **ML Kit Barcode Scanning bundled versión** verificada contra `developers.google.com/ml-kit/vision/barcode-scanning/android`.
- [ ] **Permiso `android.permission.CAMERA`**: confirmar que se concede como runtime permission estándar (no especial en HyperOS — único caso conocido de permiso problemático en HyperOS es el SYSTEM_ALERT_WINDOW y autostart, no cámara).
- [ ] **Verificar que `cameraProvider.bindToLifecycle` libera la cámara correctamente al pasar a STOPPED** en POCO F5 con HyperOS — algunos OEMs han tenido bugs históricos con CameraX y lifecycle. Si se detecta retain, añadir `cameraProvider.unbindAll()` explícito en `onStop` del composable.

Estos checks NO bloquean Phase 1 (que es modelado conceptual). Se ejecutan durante el primer task de implementación que toque las dependencias.
