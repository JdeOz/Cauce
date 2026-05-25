# ADR-010: Método de apagado de la alarma como `sealed interface DismissMethod`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Una de las features distintivas de Cue es que el método para apagar la alarma sea **intercambiable**:

- **Hoy:** simple botón "Aceptar".
- **Futuro:** escanear un QR, resolver un problema matemático, escribir el RFC, etc.

Sin diseño previo, este eje termina cableado en la `AlarmRingActivity` con `if (method == "button") ... else if ...`. Eso obliga a tocar la Activity, el VM y el manifest cada vez que se añade un método nuevo.

## Decisión

El método de apagado se modela en el dominio como `sealed interface DismissMethod`. Cada variante (data class o data object) lleva su configuración. La `AlarmRingActivity` recibe la `DismissMethod` de la alarma activa y delega en un `DismissComposable` que decide qué UI renderizar vía `when` exhaustivo. La lógica de validación de "el usuario completó el método" se ejecuta en el VM y se notifica como `StateFlow<DismissState>`.

## Razones

1. **Es la única abstracción que el diseño del producto obliga desde día 1.** El resto se añade cuando duela.
2. **`when` exhaustivo sobre sealed da seguridad de compilación.** Cuando se añade una variante nueva, el compilador marca todos los sitios que hay que actualizar.
3. **Modelo en `domain/` puro:** la `DismissMethod` no tiene dependencias Android — testeable con JUnit puro y serializable (Room TypeConverter o JSON).

## Consecuencias

### Positivas
- Añadir un método nuevo = añadir una variante + su rama en el `when` + Composable correspondiente. Sin tocar Activity ni VM principal.
- Tests por método independientes.

### Negativas
- Hoy con solo `ButtonTap` parece sobre-diseño. Pero el costo es ~30 líneas más vs. lo que ahorra a futuro.

### Neutrales
- La persistencia en Room requiere un `TypeConverter` que serialice la `DismissMethod` (recomendado JSON via `kotlinx.serialization`, que ya viene en el scaffold).

## Implementación

```kotlin
// domain/DismissMethod.kt
@Serializable
sealed interface DismissMethod {
    @Serializable
    data object ButtonTap : DismissMethod

    // Futuro:
    // @Serializable data class QrScan(val expectedPayload: String) : DismissMethod
    // @Serializable data class MathProblem(val difficulty: Difficulty) : DismissMethod
}
```

```kotlin
// presentation/alarm/ring/AlarmRingViewModel.kt
class AlarmRingViewModel @Inject constructor(...) : ViewModel() {
    fun onUserDismissed() = viewModelScope.launch {
        when (val method = currentAlarm.dismissMethod) {
            is DismissMethod.ButtonTap -> dismiss()
            // is DismissMethod.QrScan -> { /* validar payload */ }
        }
    }
}
```

```kotlin
// presentation/alarm/ring/DismissComposable.kt
@Composable
fun DismissComposable(method: DismissMethod, onCompleted: () -> Unit) {
    when (method) {
        is DismissMethod.ButtonTap -> ButtonDismissUi(onCompleted)
        // is DismissMethod.QrScan -> QrScanDismissUi(method, onCompleted)
    }
}
```

```kotlin
// data/local/Converters.kt
class DismissMethodConverter {
    @TypeConverter
    fun fromJson(json: String): DismissMethod = Json.decodeFromString(json)

    @TypeConverter
    fun toJson(method: DismissMethod): String = Json.encodeToString(method)
}
```

## Referencias

- [Sealed classes & interfaces — kotlinlang.org](https://kotlinlang.org/docs/sealed-classes.html)
- `@docs/architecture.md`, sección "Modelos: separación por capa".
