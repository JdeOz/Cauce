# HyperOS / Xiaomi — Checklist de permisos para Cue

POCO F5 corre HyperOS (sucesor de MIUI), el OEM Android más agresivo matando background work. Sin estos toggles activados **manualmente por el usuario**, las alarmas de Cue **no van a sonar**.

Ningún toggle de esta lista es activable por código — solo lo es por el usuario desde Ajustes. Lo que la app puede hacer es **detectar si faltan, guiar con deep links cuando existan, y mostrar instrucciones con capturas para los que no.**

## Toggles obligatorios (sin estos la app está rota)

### 1. Autostart (Inicio automático)
**Sin esto:** HyperOS NO levanta la app cuando llega un broadcast — incluyendo el trigger de `AlarmManager`. La alarma simplemente no se ejecuta.

**Ruta UI:**
- Seguridad → Permisos → Autostart → Cue → ON
- Alternativa: Ajustes → Aplicaciones → Cue → Otros permisos → Autostart → ON

**Deep link** (no garantizado entre versiones de HyperOS):
```kotlin
val intent = Intent().apply {
    component = ComponentName(
        "com.miui.securitycenter",
        "com.miui.permcenter.autostart.AutoStartManagementActivity"
    )
}
try { context.startActivity(intent) } catch (e: ActivityNotFoundException) { /* fallback a Ajustes generales */ }
```

### 2. Sin restricciones de batería
**Sin esto:** HyperOS hiberna la app después de minutos en background, matando cualquier alarma pendiente.

**Ruta UI:** Ajustes → Aplicaciones → Cue → Batería → Sin restricciones.

**Deep link** (Android estándar, HyperOS lo respeta):
```kotlin
val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
    data = Uri.parse("package:${context.packageName}")
}
context.startActivity(intent)
```

### 3. Mostrar en pantalla de bloqueo
**Sin esto:** la `AlarmRingActivity` con `showWhenLocked=true` se cancela o queda detrás del lock screen nativo de HyperOS.

**Ruta UI:** Ajustes → Aplicaciones → Cue → Otros permisos → Mostrar en pantalla de bloqueo → ON.

**Sin deep link estándar.** Explicar con capturas.

### 4. Mostrar ventanas emergentes en background
**Sin esto:** `startActivity()` desde `AlarmRingService` falla silenciosamente cuando el teléfono está en uso por otra app. Es el equivalente conceptual a `SYSTEM_ALERT_WINDOW`, pero como capa propia de MIUI/HyperOS.

**Ruta UI:** Ajustes → Aplicaciones → Cue → Otros permisos → Mostrar ventanas emergentes mientras se ejecuta en segundo plano → ON.

### 5. Notificaciones de pantalla completa (`USE_FULL_SCREEN_INTENT`)
**Sin esto:** las notifs con `setFullScreenIntent()` no abren la Activity automáticamente.

**Ruta UI:** Ajustes → Notificaciones → Notificaciones de pantalla completa → Cue → ON.

**Deep link:**
```kotlin
val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
    data = Uri.parse("package:${context.packageName}")
}
```

## Toggles opcionales (ayudan pero no críticos)

### Bloquear en recientes (candado)
Cuando Cue aparece en la vista de Recents, mantener el candado evita que HyperOS la mate cuando se hace "Cerrar todas". Solo accionable por el usuario manualmente: vista de Recents → mantener pulsada la tarjeta de Cue → tocar candado.

### Notificaciones flotantes
Ajustes → Notificaciones → Cue → Notificaciones flotantes → ON.

## Verificación runtime

Función que la app debe llamar al abrir y cada vez que vuelve a foreground:

```kotlin
fun checkHyperOsPermissions(context: Context): List<MissingPermission> {
    val missing = mutableListOf<MissingPermission>()

    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
        missing.add(MissingPermission.BatteryOptimization)
    }

    if (!Settings.canDrawOverlays(context)) {
        missing.add(MissingPermission.Overlay)
    }

    val nm = context.getSystemService(NotificationManager::class.java)
    if (!nm.canUseFullScreenIntent()) {
        missing.add(MissingPermission.FullScreenIntent)
    }

    val am = context.getSystemService(AlarmManager::class.java)
    if (!am.canScheduleExactAlarms()) {
        missing.add(MissingPermission.ExactAlarm)
    }

    // Autostart, lock screen, background popup NO tienen API pública para chequear.
    // Solo se pueden inferir indirectamente observando si el comportamiento falla.
    return missing
}
```

## Estrategia de onboarding en la app

1. **Pantalla de Onboarding obligatoria al primer launch.** Checklist visual de los 5 toggles obligatorios.
2. Cada item con su botón "Conceder" que abre el deep link cuando existe; para los que no (autostart, lock screen, background popup), botón "Abrir Ajustes" + texto + screenshot.
3. Al volver de Ajustes, re-chequear y refrescar UI.
4. **No dejar avanzar al uso real de la app hasta que los críticos estén concedidos.**
5. Re-chequear en `Activity.onResume()` del Home — el usuario puede haber revocado.

## Cómo explicarlo sin frustrar

- Mostrar **el porqué** de cada permiso ("sin esto, tu alarma de las 7am no sonará").
- Lenguaje suave: "HyperOS de Xiaomi es muy estricto con apps en background — esto es normal."
- Pasos numerados, capturas de pantalla del propio dispositivo del usuario.
- Diferenciar visualmente "permisos Android estándar" de "permisos específicos de HyperOS".

## Referencias

- [dontkillmyapp.com/xiaomi](https://dontkillmyapp.com/xiaomi) — biblia comunitaria sobre OEM killers
- [Xiaomi developer forum](https://dev.mi.com/) — oficial pero pobre en docs
- ADR-001 (Scheduling), ADR-003 (Activity sobre Lock Screen), ADR-005 (PendingIntent BAL) — todas dependen de que estos toggles estén concedidos.
