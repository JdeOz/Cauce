# ADR-012: Testabilidad de capa Android sin Robolectric — abstraer APIs del sistema

**Estado:** Aceptada
**Fecha:** 2026-05-26

## Contexto

Durante la implementación de US2 (onboarding HyperOS), el test unitario T026 (`HyperOsPermissionsCheckerTest`) se "skipeó" en US2 original con la justificación "requiere Robolectric o Mockito no configurados". Eso era deuda técnica disfrazada — el código tenía `Context.getSystemService(...)` directo embebido en `HyperOsPermissionsChecker`, lo que lo hacía impossible de testear con JUnit puro.

El problema más general: ¿cómo testar lógica que **orquesta APIs Android** sin depender de un device físico o framework de simulación (Robolectric añade ~2s de startup por test, Mockito puede mockear estática con cuidado pero complejiza el setup)?

## Decisión

**Abstraer las APIs Android como interfaces inyectables en `data/`, no consumirlas directamente desde la clase que orquesta la lógica.**

Patrón aplicado en la refactorización de US2 (2026-05-26):

1. **Una interface por contrato** en `data/<feature>/`:
   - `PermissionVerifier` — wrappea `PowerManager`, `Settings`, `NotificationManager`, `AlarmManager`, `ContextCompat`.
   - `HyperOsPermissionsAck` (movido a `domain/`) — wrappea `SharedPreferences`.
2. **Implementación real Android-aware** en `data/`:
   - `AndroidPermissionVerifier` — la impl con `Context.getSystemService(...)`.
   - `AndroidHyperOsPermissionsAck` — la impl con `SharedPreferences`.
3. **La clase orquestadora recibe las interfaces, no Context** (cuando aplique):
   - `HyperOsPermissionsChecker(verifier: PermissionVerifier, ack: HyperOsPermissionsAck)` — sin `Context`, testable con fakes puros.
4. **Hilt `@Binds`** en `di/PermissionsModule.kt` para el wiring runtime.
5. **Si la clase aún necesita Context para algo que NO se puede abstraer en interface** (como construir `Intent` con `Uri.parse("package:${context.packageName}")` para deep links), **separar esa responsabilidad** en una clase aparte (`PermissionDeepLinkResolver`). Single Responsibility Principle aplicado.

El resultado: tests JUnit puros con fakes inline como nested classes en el archivo de test. Sin Robolectric. Sin Mockito. Sin device.

## Razones

1. **Test feedback loop más rápido.** Robolectric añade segundos por test al startup; con fakes inline, 7 tests del Checker corren en <1 segundo.
2. **Clean Architecture mejor honrada.** Las APIs Android son detalles de implementación (`data/`); la lógica de "construir el state" es agnóstica.
3. **Diseño que sobrevive cambios de plataforma.** Si Android 16 cambia `canScheduleExactAlarms()` por otro nombre, sólo se actualiza `AndroidPermissionVerifier`. La lógica del Checker y sus tests no cambian.
4. **Sin deps de testing pesadas.** Robolectric requiere ~10 MB en `testRuntimeClasspath` y configuración con resources fakes. Evitarlo es mantener `build.gradle.kts` mínimo.

## Consecuencias

### Positivas
- Tests unitarios rapidísimos (todo en JVM, sin Android runtime).
- Lógica testeable sin device físico.
- Mejor separación de responsabilidades.

### Negativas
- Más boilerplate: una interface + una impl por API Android. Compensado por la simplicidad de los tests.
- Hilt `@Binds` puede confundir a contribuyentes nuevos (vs `@Provides`). Mitigación: documentación + ejemplos.

### Neutrales
- Si en el futuro se necesita testear código que requiere `Activity` o `Context` real (UI, lifecycle, etc.), Robolectric sigue siendo el camino. Este patrón NO sustituye Robolectric en esos casos — sólo permite evitar Robolectric donde la lógica es agnóstica al runtime Android.

## Implementación

### Antes (acoplado a Context, no testeable sin Robolectric)

```kotlin
@Singleton
class HyperOsPermissionsChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ack: HyperOsPermissionsAck,
) {
    fun check(): HyperOsPermissionsState {
        val pm = context.getSystemService(PowerManager::class.java)
        // ... más getSystemService directo
    }
}
```

### Después (abstracción + fake inyectable)

```kotlin
// data/permissions/PermissionVerifier.kt
interface PermissionVerifier {
    fun isIgnoringBatteryOptimizations(): Boolean
    fun canDrawOverlays(): Boolean
    fun canUseFullScreenIntent(): Boolean
    fun canScheduleExactAlarms(): Boolean
    fun hasPostNotifications(): Boolean
}

// data/permissions/AndroidPermissionVerifier.kt
@Singleton
class AndroidPermissionVerifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : PermissionVerifier {
    override fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    // ... idem para los demás
}

// data/permissions/HyperOsPermissionsChecker.kt
@Singleton
class HyperOsPermissionsChecker @Inject constructor(
    private val verifier: PermissionVerifier,
    private val ack: HyperOsPermissionsAck,
) {
    fun check(): HyperOsPermissionsState {
        val verifiable = mapOf(
            MissingPermission.BATTERY_OPTIMIZATION to verifier.isIgnoringBatteryOptimizations(),
            // ...
        )
        return HyperOsPermissionsState(verifiable, ack.load())
    }
}

// di/PermissionsModule.kt
@Module
@InstallIn(SingletonComponent::class)
abstract class PermissionsModule {
    @Binds @Singleton
    abstract fun bindPermissionVerifier(impl: AndroidPermissionVerifier): PermissionVerifier
    // ...
}

// test/.../HyperOsPermissionsCheckerTest.kt
class HyperOsPermissionsCheckerTest {
    private class FakeVerifier(/* defaults */) : PermissionVerifier { /* impl */ }
    private class FakeAck(/* defaults */) : HyperOsPermissionsAck { /* impl */ }

    @Test fun `check reflects verifier state`() {
        val checker = HyperOsPermissionsChecker(FakeVerifier(battery = false), FakeAck())
        assertFalse(checker.check().verifiable[MissingPermission.BATTERY_OPTIMIZATION]!!)
    }
}
```

7 tests unitarios JUnit puros. Cero deps de testing pesadas. Cero device.

## Aplicación a features futuras

Este patrón se aplicará en feature 002 (scheduling) cuando se introduzca `AlarmScheduler`:
- Interface `AlarmScheduler` en `domain/scheduler/` con métodos `schedule(alarm, triggerAt)`, `cancel(id)`.
- Impl `AndroidAlarmScheduler` en `data/scheduler/` con `AlarmManager.setAlarmClock`.
- Tests de los casos de uso de scheduling con `FakeAlarmScheduler` que registra invocaciones sin llamar al sistema.

## Cuándo NO aplicar este patrón

- Cuando la lógica que necesitas testar **es** trivial wrapping de Android API (e.g. el propio `AndroidPermissionVerifier`). En ese caso, su test es instrumentado / manual / no aplica (es deferring al sistema).
- Cuando el costo del refactor supera el valor del test (e.g. clase de 10 líneas que solo es boilerplate).
- Cuando ya hay un test instrumentado robusto que cubre el caso (no duplicar coverage).

## Referencias

- [Testing in Android — fakes vs mocks](https://developer.android.com/training/testing/fundamentals)
- Constitution §II (Clean Architecture estricta) y §VII (Disciplina portfolio).
- ADR-007 (Hilt como DI — base para `@Binds`).
- Tareas T010 (refactor) y T026 (test) del tasks.md, changelog 2026-05-26.
