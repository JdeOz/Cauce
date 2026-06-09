# ADR-019: Deep-link onboarding 6.2 → HyperOS checklist (Navigation 3 nested graph)

**Estado:** Propuesta
**Fecha:** 2026-06-09

## Contexto

El clarify Q3 decidió que la sub-pantalla 6.2 del onboarding (Permisos) debe solicitar primero permisos runtime (Notificaciones, Alarmas exactas) y, después de completarlos, mostrar una sección "Configurar HyperOS" con un botón que lleve al checklist HyperOS preexistente de feature 001. Esto reduce el riesgo de que el primer disparo de la matutina falle por configuración HyperOS olvidada — el principal modo de fallo en POCO F5.

La pregunta técnica: ¿cómo integrar el flujo HyperOS (que vive en `presentation/permissions/HyperOsPermissionsScreen.kt`) dentro del flujo de onboarding, manteniendo back stack coherente?

## Decisión

Se modela como **nested NavGraph** dentro del NavGraph principal de la app, usando `androidx.navigation3`. El onboarding tiene su propio sub-flow con 3 destinos: `WelcomeRoute`, `PermissionsRoute`, `StartSmallRoute`. La `HyperOsPermissionsScreen` se accede vía navegación dentro del mismo subgraph (no como destino top-level), de modo que back desde HyperOS devuelve a `PermissionsRoute` (no salta a `WelcomeRoute` ni sale del onboarding).

El estado del onboarding se hoistea en `OnboardingViewModel` (compartido entre las pantallas del subgraph via `hiltViewModel(backStackEntry = navController.getBackStackEntry(onboardingRoute))`). Cuando la `HyperOsPermissionsScreen` marca el ack (vía `HyperOsPermissionsAck`), el `OnboardingViewModel` lo observa.

El botón "Después" del onboarding 6.2 hace `popBackStack` hasta `PermissionsRoute` y luego navega directo a `StartSmallRoute` (saltando la sub-vista HyperOS si estuviera abierta).

## Alternativas consideradas

| Opción | Pros | Contras | Veredicto |
|---|---|---|---|
| Duplicar el checklist HyperOS como pantalla nueva dentro de onboarding | Aislado, sin coupling con feature 001 | Viola DRY; el módulo de permisos es la fuente de verdad; doble mantenimiento | Rechazada |
| Dialog modal dentro de 6.2 con un mini-checklist | Una sola pantalla, sin navegación | Dialog es para confirmaciones cortas, no para flujos con scroll de N items; UX malo | Rechazada |
| Navegar a `HyperOsPermissionsScreen` como destino top-level (saliendo del onboarding) | Reusa el composable existente sin cambios | Back stack pierde el flujo onboarding; el usuario puede no saber cómo "continuar" después | Rechazada |
| Nested NavGraph para onboarding con `HyperOsPermissionsScreen` dentro | Back stack coherente; reusa el composable; estado compartido vía VM scope | Requiere refactor menor del entry point del onboarding | **Elegida** |

## Razones

1. **Back stack natural**. Back desde HyperOS vuelve a 6.2. Back desde 6.2 vuelve a 6.1 (Bienvenida). Sin saltos extraños.
2. **Reuso del composable**. `HyperOsPermissionsScreen` es uno de los entregables más probados de feature 001. Duplicar el código sería contradictorio con principio VI (entrega limpia).
3. **Estado compartido natural**. Navigation 3 permite scope un ViewModel a un subgraph (via `backStackEntry`). El `OnboardingViewModel` mantiene el estado entre 6.1, 6.2 y 6.3 sin gymnastics.
4. **Skip con "Después" simple**. Un `popBackStack(StartSmallRoute, inclusive=false)` salta todo el sub-flow de permisos limpiamente.

## Consecuencias

### Positivas
- Reuso 100% del módulo de permisos. Cualquier mejora futura al checklist HyperOS se beneficia automáticamente al onboarding.
- El back stack coincide con la expectativa del usuario.
- Tests de Navigation 3 son straightforward: verificar destinos, verificar transiciones, verificar back stack.

### Negativas
- Pequeño refactor del entry point del onboarding (es nuevo, no es deuda).
- Si en el futuro queremos un onboarding más complejo (ej. tour interactivo), hay que diseñar cómo se integra con esta arquitectura. Para 3-4 pantallas es trivial.

### Neutrales
- El `OnboardingViewModel` necesita un scope que sobreviva el back/forward dentro del subgraph. Navigation 3 lo provee via `hiltViewModel(navBackStackEntry)`.

## Implementación

```kotlin
// presentation/onboarding/OnboardingNavigation.kt
@Composable
fun OnboardingNavGraph(
    onboardingComplete: () -> Unit,
) {
    val onboardingNavController = rememberNavController()
    NavHost(
        navController = onboardingNavController,
        startDestination = "welcome",
        route = "onboarding",
    ) {
        composable("welcome") { backStackEntry ->
            val vm = onboardingNavController.sharedOnboardingViewModel(backStackEntry)
            WelcomeScreen(onContinue = { onboardingNavController.navigate("permissions") })
        }
        composable("permissions") { backStackEntry ->
            val vm = onboardingNavController.sharedOnboardingViewModel(backStackEntry)
            PermissionsScreen(
                viewModel = vm,
                onOpenHyperOs = { onboardingNavController.navigate("permissions/hyperos") },
                onContinue = { onboardingNavController.navigate("start_small") },
                onSkip = {
                    // "Después": salta runtime + HyperOS, va directo a 6.3
                    onboardingNavController.navigate("start_small") {
                        popUpTo("permissions") { inclusive = false }
                    }
                },
            )
        }
        composable("permissions/hyperos") {
            // Reuso del composable existente de feature 001
            HyperOsPermissionsScreen(
                onAcked = {
                    onboardingNavController.popBackStack()  // vuelve a 6.2
                },
            )
        }
        composable("start_small") { backStackEntry ->
            val vm = onboardingNavController.sharedOnboardingViewModel(backStackEntry)
            StartSmallScreen(onFinish = {
                vm.markOnboardingComplete()
                onboardingComplete()
            })
        }
    }
}

@Composable
private fun NavController.sharedOnboardingViewModel(
    backStackEntry: NavBackStackEntry,
): OnboardingViewModel {
    val parentEntry = remember(backStackEntry) {
        this.getBackStackEntry("onboarding")
    }
    return hiltViewModel(parentEntry)
}
```

## Referencias

- [Navigation 3 - Nested graphs](https://developer.android.com/jetpack/androidx/releases/navigation3)
- [Sharing ViewModel between Composables](https://developer.android.com/topic/libraries/architecture/viewmodel#sharing)
- ADRs relacionadas: `@009-navigation3.md`, `@010-dismiss-method-sealed-interface.md` (reuso de feature 001 mismo principio)
- Spec: FR-036, FR-038
- Clarification: `spec.md` Q3 (sesión 2026-06-09)
- Research: `research.md` R8
