# ADR-009: Navegación con `androidx.navigation3`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Cue tiene dos pantallas principales en el grafo (`AlarmList`, `AlarmEdit`) y va a crecer (Onboarding HyperOS, Settings, etc.). Opciones:

- **`androidx.navigation3`** — nueva generación, basada en `NavBackStack<Any>` con keys tipadas. Es lo que viene en el scaffold de `android create` con AGP 9.
- **`androidx.navigation.compose`** — legacy pero aún soportado. Strings como routes.
- **Decompose / Voyager** — alternativas KMP-friendly.

## Decisión

Usar **`androidx.navigation3` 1.1.0** con keys tipadas en `domain/navigation/NavKey.kt`.

## Razones

1. **Es lo que el scaffold de Google trajo por defecto** — la elección curada del equipo Android para nuevos proyectos en 2026.
2. **Keys tipadas eliminan errores de strings** en routes (típico en `navigation.compose`).
3. **Integración nativa con `lifecycle-viewmodel-navigation3`** para scoping correcto de ViewModels al destino.

## Consecuencias

### Positivas
- Type safety en navegación.
- Sin más mantenimiento de strings de rutas.

### Negativas
- API más nueva, menos contenido en internet vs `navigation.compose`. La doc oficial cubre lo necesario.

### Neutrales
- Si en el futuro Cue va KMP, habría que migrar a Decompose. Acepto ese costo si llega.

## Implementación

```kotlin
// domain/navigation/NavKey.kt
sealed interface NavKey {
    data object AlarmList : NavKey
    data class AlarmEdit(val alarmId: Long? = null) : NavKey
    data object HyperOsOnboarding : NavKey
}
```

```kotlin
// presentation/Navigation.kt
@Composable
fun CueNavHost() {
    val backStack = rememberNavBackStack<NavKey>(NavKey.AlarmList)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<NavKey.AlarmList> {
                AlarmListScreen(
                    onAddClick = { backStack.add(NavKey.AlarmEdit()) },
                    onEditClick = { id -> backStack.add(NavKey.AlarmEdit(id)) },
                )
            }
            entry<NavKey.AlarmEdit> { key ->
                AlarmEditScreen(
                    alarmId = key.alarmId,
                    onSaved = { backStack.removeLastOrNull() },
                )
            }
        }
    )
}
```

## Referencias

- [developer.android.com/jetpack/androidx/releases/navigation3](https://developer.android.com/jetpack/androidx/releases/navigation3)
- ADR-007 (Hilt para ViewModels scoped por destino).
