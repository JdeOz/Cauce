# ADR-007: Inyección de dependencias con Hilt

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Cue tiene componentes con dependencias múltiples desde el inicio (Repository, AlarmScheduler, AlarmRinger, Database, etc.) y va a crecer. Opciones de DI consideradas:

| Opción | Pros | Contras |
|---|---|---|
| Hilt | Compile-time safety, integraciones Jetpack (`@HiltViewModel`, `@HiltAndroidApp`), Google-blessed | Algo de boilerplate, KSP requerido |
| Koin | Runtime, Kotlin-friendly, minimal boilerplate | Errores en runtime, no compile-safe |
| Manual (AppContainer) | Cero deps, simplicidad máxima | Inviable a 5+ pantallas con services |

## Decisión

Usar **Hilt 2.59.2** (primera versión con soporte AGP 9, requiere Gradle 9.1+) con **KSP 2.3.8** (no KAPT). `CueApplication` anotada con `@HiltAndroidApp`. ViewModels con `@HiltViewModel`. Activities y Services con `@AndroidEntryPoint`. Módulos Hilt en `di/`.

## Razones

1. **Compile-time safety:** si una dependencia no puede resolverse, el build falla. Con Koin se descubre en runtime.
2. **`@HiltViewModel` + `hilt-navigation-compose`** inyectan ViewModels con coherencia con el ciclo de vida de navigation3. Sin Hilt habría que escribir un `ViewModelProvider.Factory` por VM.
3. **KSP en lugar de KAPT:** ~2x más rápido y soporta Kotlin 2.x sin issues. KAPT está en modo mantenimiento.

## Consecuencias

### Positivas
- Resolución de deps verificada en compile-time.
- Integración natural con Jetpack (VM, Worker, Navigation).

### Negativas
- KSP añade build time (visible la primera vez, marginal en incrementales).
- Boilerplate en módulos `di/` — aceptable por el upside.

### Neutrales
- Hay que recordar añadir `@Inject` a constructores. Las clases sin él no son resolubles.

## Implementación

```kotlin
// CueApplication.kt
@HiltAndroidApp
class CueApplication : Application()

// MainActivity.kt
@AndroidEntryPoint
class MainActivity : ComponentActivity() { ... }

// di/RepositoryModule.kt
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAlarmRepository(impl: AlarmRepositoryImpl): AlarmRepository
}

// presentation/alarm/list/AlarmListViewModel.kt
@HiltViewModel
class AlarmListViewModel @Inject constructor(
    private val getAlarms: GetAlarmsUseCase,
    private val toggleAlarm: ToggleAlarmUseCase,
) : ViewModel() { ... }
```

## Referencias

- [developer.android.com/training/dependency-injection/hilt-android](https://developer.android.com/training/dependency-injection/hilt-android)
- ADR-008 (Room), ADR-009 (navigation3).
