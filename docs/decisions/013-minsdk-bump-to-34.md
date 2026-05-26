# ADR-013: Bump `minSdk` 31 → 34 (Android 14)

**Estado:** Aceptada
**Fecha:** 2026-05-26

## Contexto

Durante la ejecución de Android Lint (T036 de tasks.md) tras la implementación de US1 + US2 + bugfixes, se detectaron 2 errores `NewApi` y 4 warnings `InlinedApi` por uso de APIs Android 14 (API 34) con `minSdk=31` declarado:

| API usada | Requiere | Donde |
|---|---|---|
| `ActivityOptions.setPendingIntentBackgroundActivityStartMode` | API 34 | `AlarmRingService.handleRing` (BAL opt-in para Android 15+) |
| `NotificationManager.canUseFullScreenIntent` | API 34 | `AndroidPermissionVerifier.canUseFullScreenIntent` |
| `ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED` | API 34 | `AlarmRingService.handleRing` (FGS type) |
| `ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED` | API 34 | idem BAL |
| `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` | API 34 | `PermissionDeepLinkResolver` |
| `Manifest.permission.POST_NOTIFICATIONS` | API 33 | `AndroidPermissionVerifier.hasPostNotifications` |

En un device Android 12 o 13, la app crashearía con `NoSuchMethodError` al invocar estos métodos. El `minSdk=31` original fue una decisión aspiracional del Paso 0 sin contemplar que el spike usaría APIs específicas de Android 14.

## Decisión

Bumpear `minSdk` de 31 (Android 12) a **34 (Android 14)** en `app/build.gradle.kts`. Sin guards `Build.VERSION.SDK_INT` en código — todas las APIs requeridas son nativas del `minSdk` declarado.

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| **Mantener `minSdk=31` + añadir guards `Build.VERSION`** | Soporta Android 12/13 | Comportamiento divergente entre versiones (FGS tipo distinto, BAL no opt-in, etc.) — funcionalidad NO garantizada en 31-33. Código más complejo con if-else por cada API call. | ❌ Rechazada |
| **Bump `minSdk=33`** (Android 13) | Soporta Android 13 con guards puntuales para Android 14 | Sigue requiriendo guards para BAL/FGS systemExempted/canUseFullScreenIntent. Punto medio incómodo. | ❌ Rechazada |
| **Bump `minSdk=34`** (Android 14) | Sin guards, código limpio, comportamiento garantizado en todos los devices soportados | Pierde compatibilidad con Android 12/13 (~10-15% de devices Android globales en mayo 2026) | ✅ **Elegida** |

## Razones

1. **Coherencia con la realidad del producto.** Cue es para uso personal del autor; su POCO F5 corre Android 14+/15. La compatibilidad con devices Android 12/13 no aporta valor real.
2. **"Lo más moderno posible" del Paso 0.** El brief original priorizaba modernidad sobre compatibilidad. `minSdk=31` fue una decisión conservadora que el spike demostró innecesaria.
3. **Sin deuda de runtime divergente.** Con guards, habríamos tenido una rama de código que nunca se ejecuta en el device real → código sin testear → bugs latentes.
4. **El stack ya estaba en Android 14+ implícitamente.** Las APIs usadas (FGS systemExempted, BAL opt-in, full screen intent permission) son todas Android 14. Declarar `minSdk=31` mentía sobre el verdadero requisito.

## Consecuencias

### Positivas
- Código limpio sin `if (Build.VERSION.SDK_INT >= 34)` por cada API.
- Lint pasa sin errores `NewApi`.
- Comportamiento funcional garantizado en todo device soportado.
- ADRs 002, 003, 005, 006 (que asumen Android 14+) son ahora coherentes con `minSdk`.

### Negativas
- Pierde compatibilidad con Android 12/13 (~10-15% del parque Android global en mayo 2026). No afecta al uso personal.
- Si en el futuro alguien quiere publicar la app, hay un techo de devices compatible. Resolver entonces, no ahora.

### Neutrales
- `targetSdk = 36` (Android 16) sigue inalterado.
- Permisos y comportamientos del manifest siguen siendo los mismos (todos compatibles con Android 14+).
- `mipmap-anydpi-v26` queda redundante (siempre estamos en API 26+ con minSdk=34) — lint lo señaló como warning, lo dejamos como cosmético sin prioridad.

## Implementación

```kotlin
// app/build.gradle.kts
android {
    defaultConfig {
        minSdk = 34  // antes: 31
        // ...
    }
}
```

Sin cambios al código fuente — las APIs usadas dejaron de ser "NewApi" automáticamente.

## Documentos actualizados

- `app/build.gradle.kts`
- `CLAUDE.md` (proyecto) — tabla Stack
- `.specify/memory/constitution.md` — Technology Stack
- `specs/001-alarm-ring-spike/plan.md` — Technical Context
- `specs/001-alarm-ring-spike/spec.md` — Assumptions

## Referencias

- [developer.android.com — minSdk and uses-sdk](https://developer.android.com/guide/topics/manifest/uses-sdk-element)
- ADR-001 a 011 — todas asumen Android 14+ en su lógica.
- Constitución §Technology Stack (binding).
