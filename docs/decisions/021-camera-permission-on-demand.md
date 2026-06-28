# ADR-021: Permiso de cámara on-demand, no en onboarding inicial

**Estado:** Aceptada
**Fecha:** 2026-06-26

## Contexto

La feature 003 (QR Dismiss) requiere `android.permission.CAMERA` cuando el usuario activa el toggle "Requerir QR para apagar" en una rutina. El onboarding actual (feature 002, ADR-019) ya pide varios permisos críticos en bloque (POST_NOTIFICATIONS, USE_FULL_SCREEN_INTENT, SCHEDULE_EXACT_ALARM, SYSTEM_ALERT_WINDOW, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) + los 3 toggles HyperOS no-verificables.

Pregunta: ¿el permiso de cámara entra al onboarding (junto con los demás) o se pide on-demand cuando el usuario active el toggle?

## Decisión

El permiso `android.permission.CAMERA` se solicita **on-demand al activar el toggle "Requerir QR" por primera vez en cualquier rutina**. NO se añade al onboarding inicial.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| On-demand al activar QR | Mínimo permiso; usuarios que no usen QR nunca lo ven. Contexto explícito al pedirlo. | Requiere wiring de runtime permission en `RoutineDetailScreen`. | **Elegida** |
| Pedirlo en onboarding inicial (junto con los demás) | Una sola fricción de permisos al instalar. | Confunde — "¿por qué la app de alarmas quiere mi cámara?" sin contexto. Aumenta probabilidad de denegación en bloque. | Rechazada |
| Pedirlo cuando suene el cue por primera vez | Sólo lo ve quien activó QR + lo activa "just in time". | Riesgo crítico: usuario medio dormido, deniega por reflejo, queda atrapado con cue sonando sin opción de escanear. UX rota. | Rechazada |

## Razones

1. **Principio de mínimo permiso**: usuarios que nunca opten in al QR no tienen razón para conceder cámara. Reduce fricción de instalación.
2. **Contexto explícito**: pedir el permiso justo cuando el usuario activó el toggle es más comprensible que pedirlo abstracto en onboarding.
3. **No bloquea el path crítico de alarma**: una rutina sin QR sigue funcionando aunque la cámara esté denegada. Sólo las rutinas con QR activado dependen del permiso.
4. **Recuperación cubierta**: si el permiso fue concedido y luego revocado entre uso, FR-016 lo maneja con prompt + acción directa a settings cuando suene el cue.

## Consecuencias

### Positivas
- Onboarding no se infla con un permiso que la mayoría de slots no necesitarán.
- Cámara nunca abierta para usuarios que no opten in (privacy by default).
- Educación implícita: el permiso aparece en el contexto correcto, no como ruido al instalar.

### Negativas
- Pequeña fricción adicional al activar el toggle por primera vez (un dialog de Android).
- Requiere wiring de `ActivityResultContracts.RequestPermission` en `RoutineDetailScreen` (boilerplate menor).

### Neutrales
- El permiso `android.permission.CAMERA` declarado en el manifest, pero NO se añade a `MissingPermission` enum (que es para permisos críticos del path de alarma). Vive como `CameraPermissionChecker` independiente que `RoutineDetailViewModel` consulta puntualmente.

## Implementación

`AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera.any" android:required="false" />
```

`android:required="false"` permite instalación en dispositivos sin cámara — degradan a `ButtonDismiss` siempre que intenten activar QR.

Flujo en `RoutineDetailScreen` cuando el usuario activa el toggle:

```kotlin
// pseudocódigo
val cameraPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted) navigate(QrRegisterRoute(routineId))
    else viewModel.revertToggleAndShowExplanation()
}

// onClick del toggle:
if (cameraGranted) navigate(QrRegisterRoute(routineId))
else cameraPermLauncher.launch(Manifest.permission.CAMERA)
```

Si el permiso fue revocado entre configuración y disparo del cue (caso FR-016), `QrDismissComposable` muestra prompt explicativo con CTA a `Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ...)` antes que el visor.

## Referencias

- [Android Runtime Permissions](https://developer.android.com/training/permissions/requesting)
- [Camera permission docs](https://developer.android.com/training/camerax/permissions)
- ADRs relacionadas: [ADR-019](019-deeplink-onboarding-hyperos.md) sobre el patrón de permisos en onboarding (no afectado), [ADR-020](020-qr-scanner-mlkit-camerax.md) sobre la librería que requiere este permiso.
