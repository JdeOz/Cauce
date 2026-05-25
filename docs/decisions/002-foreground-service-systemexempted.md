# ADR-002: ForegroundService de la alarma usa type `systemExempted`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Desde Android 14 (API 34), todo `ForegroundService` debe declarar un `foregroundServiceType` específico, y cada tipo trae su propio permiso (`FOREGROUND_SERVICE_<TYPE>`). El tipo elegido condiciona qué puede hacer el servicio y cuánto tiempo puede vivir.

Cue lanza un FGS (`AlarmRingService`) cuando dispara una alarma — reproduce sonido, vibra, mantiene el wake lock, y dispara la `AlarmRingActivity`. Este servicio:

- No es media playback (no es una app musical).
- No es location, camera, microphone, etc.
- No es `shortService` — puede durar > 3 minutos si el usuario tarda en apagarla.
- No es `specialUse` — encaja en una categoría reconocida por el sistema.

## Decisión

`AlarmRingService` declara `foregroundServiceType="systemExempted"` en el `AndroidManifest`. La app declara los permisos `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`, además de `USE_EXACT_ALARM`/`SCHEDULE_EXACT_ALARM` para que el sistema permita usar `systemExempted` legítimamente.

## Razones

1. **`systemExempted` está diseñado exactamente para esto.** La documentación de Android lo lista como el tipo para apps de alarma, recordatorios y calendario.
2. **Sin restricción de duración.** A diferencia de `shortService` (3 min), `systemExempted` puede vivir mientras la alarma esté sonando.
3. **Sin restricciones de inicio en background.** El servicio se puede iniciar desde un `BroadcastReceiver` (el de la alarma) sin caer en las restricciones BAL/BFS de Android 12+.

## Consecuencias

### Positivas
- Servicio robusto que sobrevive lo que la alarma necesite.
- Inicio en background permitido legítimamente.

### Negativas
- Requiere que la app tenga al menos uno de los permisos "exempted" (`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, etc.) para validarlo. Sin eso, el sistema rechaza el `startForeground`.

### Neutrales
- El usuario no ve el tipo — solo ve la notificación del FGS.

## Implementación

```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED"/>
<uses-permission android:name="android.permission.USE_EXACT_ALARM"/>
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"/>

<application>
    <service
        android:name=".data.ringer.AlarmRingService"
        android:foregroundServiceType="systemExempted"
        android:exported="false"/>
</application>
```

```kotlin
@AndroidEntryPoint
class AlarmRingService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = buildNotification()
        startForeground(
            NOTIF_ID,
            notif,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
        )
        // ... reproducir audio, vibrar, lanzar Activity
        return START_NOT_STICKY
    }
}
```

## Referencias

- [developer.android.com/develop/background-work/services/fgs/service-types](https://developer.android.com/develop/background-work/services/fgs/service-types)
- ADR-001 (setAlarmClock), ADR-003 (AlarmRingActivity), ADR-006 (audio).
