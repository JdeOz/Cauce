# ADR-008: Persistencia local con Room

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Cue necesita guardar:
- Lista de alarmas con sus configuraciones (hora, días, label, tono, vibrate, dismiss method, etc.).
- Historial de disparos (para futuras analíticas: "te perdiste 3 alarmas esta semana").
- Settings de la app (modo oscuro, comportamiento por defecto).

Opciones:
- **Room** — relacional, queries SQL, integración Jetpack.
- **DataStore (Proto)** — key-value tipado, ideal para settings.
- **SQLDelight** — multiplataforma, Kotlin-native.

## Decisión

- **Room 2.7.2 con KSP** para alarmas e historial (entidades relacionales). Línea 2.x en maintenance — Room 3.0 (modernización con breaking changes) se evalúa por separado si llega el caso.
- **DataStore Preferences** (cuando llegue) para settings simples (modo oscuro, etc.).
- Sin SQLDelight: no hay objetivo multiplataforma.

## Razones

1. **Room es estándar Jetpack** y se integra con `Flow` (reactividad → Compose recompone solo).
2. **Para entidades relacionales, queries SQL son más naturales** que un key-value.
3. **KSP en vez de KAPT:** match con ADR-007.

## Consecuencias

### Positivas
- Queries SQL con verificación en compile-time.
- `Flow<List<Alarm>>` se observa desde ViewModels y propaga cambios sin polling.

### Negativas
- Migraciones a mano cuando cambia el esquema (Room auto-migration ayuda en cambios simples).
- Tests instrumentados para validar queries complejas (los unit tests no ejecutan SQLite real fiablemente sin Robolectric).

### Neutrales
- Schema export a `app/schemas/` se versiona en git para diffear migraciones.

## Implementación

```kotlin
// data/local/AlarmEntity.kt
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: String,                  // ISO "HH:mm"
    val daysOfWeek: String,            // bitmask serializado
    val label: String,
    val toneUri: String?,
    val vibrate: Boolean,
    val snoozeMinutes: Int?,
    val dismissMethodJson: String,     // JSON serialized DismissMethod
    val enabled: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
    val remoteId: String? = null,      // reserva para sync futuro
)
```

```kotlin
// data/local/AlarmDao.kt
@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY time")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1")
    suspend fun getEnabled(): List<AlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Delete
    suspend fun delete(alarm: AlarmEntity)
}
```

```kotlin
// data/local/CueDatabase.kt
@Database(
    entities = [AlarmEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(DismissMethodConverter::class)
abstract class CueDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
}
```

## Referencias

- [developer.android.com/jetpack/androidx/releases/room](https://developer.android.com/jetpack/androidx/releases/room)
- ADR-004 (device-protected storage), ADR-007 (Hilt), ADR-010 (DismissMethod TypeConverter).
