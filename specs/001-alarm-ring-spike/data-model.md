# Phase 1: Data Model — Alarm Ring Spike

Este spike **no persiste entidades de negocio**. La sección "Key Entities" del spec declaró explícitamente que no aplica. Los siguientes elementos son:

1. Tipos del dominio (`sealed`, `enum`, `data class`) que viven sólo en memoria.
2. Una única key en `SharedPreferences` para preferencias del usuario sobre permisos no verificables.
3. Estado runtime efímero en el service.

Cuando la feature 2 (scheduling + persistencia) llegue, se añadirán las entidades Room en `data/local/`. Por ahora, **sin tablas, sin DAOs, sin TypeConverters**.

---

## 1. `DismissMethod` (domain/alarm/)

```kotlin
package com.tioben08.cue.domain.alarm

import kotlinx.serialization.Serializable

@Serializable
sealed interface DismissMethod {

    @Serializable
    data object ButtonTap : DismissMethod

    // ---- Variantes futuras (no implementadas en este spike) ----
    //
    // @Serializable
    // data class QrScan(val expectedPayload: String) : DismissMethod
    //
    // @Serializable
    // data class MathProblem(val difficulty: Difficulty) : DismissMethod
}
```

**Reglas**:
- `sealed` para forzar `when` exhaustivo en compilación. Añadir variante nueva → compilador marca cada sitio que necesita actualizarse.
- Anotación `@Serializable` desde día 1 — sirve cuando la feature 2 lo persista en Room vía `TypeConverter` con `kotlinx.serialization.json.Json`.
- En este spike, sólo se construye e instancia `DismissMethod.ButtonTap`. No hay UI ni configuración para elegir otro.

**Tests** (unit, JUnit puro):
- `DismissMethodTest.kt`: verificar que `when` sobre `DismissMethod` compila sin `else` cuando se enumera `ButtonTap`. Round-trip de serialización/deserialización con `Json`.

---

## 2. `MissingPermission` (domain/permissions/)

```kotlin
package com.tioben08.cue.domain.permissions

enum class MissingPermission(val severity: Severity) {
    BATTERY_OPTIMIZATION(Severity.CRITICAL),
    OVERLAY(Severity.CRITICAL),
    FULL_SCREEN_INTENT(Severity.CRITICAL),
    EXACT_ALARM(Severity.CRITICAL),
    POST_NOTIFICATIONS(Severity.CRITICAL),

    AUTOSTART_HYPEROS(Severity.CRITICAL_UNVERIFIABLE),
    LOCK_SCREEN_HYPEROS(Severity.CRITICAL_UNVERIFIABLE),
    BACKGROUND_POPUP_HYPEROS(Severity.CRITICAL_UNVERIFIABLE);

    enum class Severity { CRITICAL, CRITICAL_UNVERIFIABLE }
}
```

**Semántica de `Severity`**:
- `CRITICAL`: estado verificable runtime (API pública existe). La app sabe técnicamente si está concedido.
- `CRITICAL_UNVERIFIABLE`: sin API pública (toggles HyperOS específicos). La app muestra el item con instrucciones; el usuario marca como "ya hecho". Su estado se guarda en `SharedPreferences`.

**Sin dependencias Android** — `enum` puro de Kotlin. Test JUnit verifica ordering y severidades.

---

## 3. `HyperOsPermissionsState` (domain/permissions/)

```kotlin
package com.tioben08.cue.domain.permissions

data class HyperOsPermissionsState(
    val verifiable: Map<MissingPermission, Boolean>,
    val acknowledgedUnverifiable: Set<MissingPermission>,
) {
    init {
        require(verifiable.keys.all { it.severity == MissingPermission.Severity.CRITICAL }) {
            "verifiable solo acepta permisos CRITICAL"
        }
        require(acknowledgedUnverifiable.all { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }) {
            "acknowledgedUnverifiable solo acepta permisos CRITICAL_UNVERIFIABLE"
        }
    }

    val allGranted: Boolean
        get() {
            val verifiableOk = verifiable.values.all { it }
            val unverifiableOk = MissingPermission.entries
                .filter { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }
                .all { acknowledgedUnverifiable.contains(it) }
            return verifiableOk && unverifiableOk
        }

    fun missingForOnboarding(): List<MissingPermission> {
        val notVerified = verifiable.filter { !it.value }.keys
        val notAcknowledged = MissingPermission.entries
            .filter { it.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE }
            .filterNot { acknowledgedUnverifiable.contains(it) }
        return (notVerified + notAcknowledged).toList()
    }
}
```

**Reglas**:
- Inmutable (data class).
- Construido por `HyperOsPermissionsChecker` (data/permissions/) en cada invocación, no cacheado.
- `allGranted` y `missingForOnboarding()` son consumidos por `HyperOsPermissionsViewModel` para decidir qué renderizar.

**Tests**: unidad JUnit para los invariants del `init { require }`, para `allGranted` con permutaciones, y para `missingForOnboarding()`.

---

## 4. Estado runtime `AlarmaActiva` (data/ringer/)

NO se modela como clase explícita. El estado vive en una propiedad del `AlarmRingService`:

```kotlin
class AlarmRingService : Service() {
    companion object {
        @Volatile private var isRunningInternal: Boolean = false
        val isRunning: Boolean get() = isRunningInternal
    }
    ...
}
```

**Reglas**:
- `@Volatile` para visibilidad cross-thread (el receiver puede consultarlo desde un hilo distinto).
- Sólo se modifica desde el service en `onCreate`/`onDestroy`.
- Consumido por `AlarmTriggerReceiver.onReceive` para implementar FR-016 (descartar trigger duplicado).
- **Excepción consciente al principio II** (Clean Architecture): este flag vive en `data/` y se accede como propiedad estática desde `data/` también — no escapa de la capa, no la consume `presentation/`. Aceptable.

---

## 5. Persistencia: `SharedPreferences`

**Una sola key**:
- `acknowledged_hyperos_permissions`: `Set<String>` con los nombres del enum `MissingPermission` que el usuario marcó como "ya concedidos" para los toggles `CRITICAL_UNVERIFIABLE`.

```kotlin
// data/permissions/HyperOsPermissionsAck.kt
class HyperOsPermissionsAck @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences("hyperos_perms", Context.MODE_PRIVATE)

    fun load(): Set<MissingPermission> =
        prefs.getStringSet("acknowledged", emptySet())
            ?.mapNotNullTo(mutableSetOf()) { runCatching { MissingPermission.valueOf(it) }.getOrNull() }
            ?: emptySet()

    fun add(perm: MissingPermission) {
        val updated = load() + perm
        prefs.edit().putStringSet("acknowledged", updated.map { it.name }.toSet()).apply()
    }

    fun remove(perm: MissingPermission) {
        val updated = load() - perm
        prefs.edit().putStringSet("acknowledged", updated.map { it.name }.toSet()).apply()
    }
}
```

**Justificación de SharedPreferences vs Room/DataStore**:
- Es una sola key con un set chico de strings.
- Room sería absurdamente over-engineering.
- DataStore Preferences sería válido pero añade dependencia que no estamos usando para nada más en este spike. Si la feature 2 introduce DataStore para settings globales, se migra esta key allá.

---

## Sin entidades Room

Este spike **no toca Room**. No hay `@Entity`, `@Dao`, `@Database`, ni `@TypeConverter` en su código. Las dependencias `androidx.room.*` ya están en `libs.versions.toml` (las cableamos en el bootstrap), pero ningún archivo Kotlin las usa en esta feature.

La feature 2 (scheduling persistente) introducirá la primera tabla `alarms` con su DAO, database y modules Hilt.
