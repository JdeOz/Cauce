# Contract: Wake-Up Alarm Config UI

**Layer**: `presentation/wakeup/`

## Componentes

### `WakeUpAlarmCard` (composable, mostrado en `NowScreen`)

- Header de la pantalla, ANTES de la lista de rutinas.
- Estado: tarjeta con icono de alarma + hora actual del despertador + switch on/off.
- Si está deshabilitado: el switch off, tap abre dialog para activar (que pide QR).
- Si está habilitado: muestra etapa 1 + etapa 2 (calculada) + estado QR registrado.
- Tap principal → abre `WakeUpAlarmConfigDialog`.

### `WakeUpAlarmConfigDialog` (composable, dialog modal)

- Input: TimePicker para etapa 1.
- Mostrar etapa 2 calculada (read-only, "+15 min").
- Sección QR: si no hay → botón "Registrar QR" → abre `QrRegisterDialog` reusado.
- Switch principal: enable/disable.
- Botones: "Guardar" / "Cancelar".
- Validación: si el user pone switch ON sin QR, "Guardar" deshabilitado.

### `WakeUpAlarmViewModel` (HiltViewModel)

```kotlin
@HiltViewModel
class WakeUpAlarmViewModel @Inject constructor(
    private val getWakeUpAlarm: GetWakeUpAlarmUseCase,
    private val configureWakeUpAlarm: ConfigureWakeUpAlarmUseCase,
    private val registerWakeUpQr: RegisterWakeUpQrUseCase,
) : ViewModel() {
    val state: StateFlow<WakeUpAlarmUiState>
    fun onTimeChanged(hour: Int, minute: Int) { ... }
    fun onQrRegistered(payload: String) { ... }
    fun onToggleEnabled(enabled: Boolean) { ... }
    fun onSave() { ... }  // dispara scheduleAlarm via use case
}
```

## Reglas

- El dialog NO renderiza la cámara directamente — reusa `QrRegisterDialog` (composable) de feature 003.
- NO se puede activar con `isEnabled=true` sin QR — UI lo bloquea + repo invariante lo rechaza.
