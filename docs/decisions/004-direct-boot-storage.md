# ADR-004: Room DB en device-protected storage + receiver `directBootAware`

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

Tras un reinicio, Android queda en **estado pre-unlock**: el almacenamiento "credential-protected" (donde vive Room por defecto) está **encriptado y no accesible** hasta que el usuario desbloquee por primera vez. Eso puede tardar minutos u horas si el teléfono está en un cajón.

Si una alarma de Cue debe dispararse en ese intervalo, falla: el `BootCompletedReceiver` no puede leer la base de datos para saber qué reprogramar.

Android ofrece **Direct Boot**: un subconjunto de almacenamiento "device-protected" que sí está accesible pre-unlock, junto con un broadcast `LOCKED_BOOT_COMPLETED` que llega antes que `BOOT_COMPLETED`.

## Decisión

La `CueDatabase` (Room) vive en **device-protected storage** vía `context.createDeviceProtectedStorageContext()`. El `BootCompletedReceiver` se declara `android:directBootAware="true"` y escucha tanto `LOCKED_BOOT_COMPLETED` como `BOOT_COMPLETED`. La `AlarmRingService` y `AlarmTriggerReceiver` también se declaran `directBootAware`.

## Razones

1. **Sin esto, las alarmas configuradas no se reprograman tras reinicio hasta que el usuario desbloquea.** Para una app de hábitos que debe ser fiable, es inaceptable.
2. **Cue no guarda datos sensibles** que requieran credential-protected storage. Las alarmas son recordatorios — no hay PII regulatoria ni claves.
3. **La fricción es mínima:** un `Context` distinto al construir Room, y un par de atributos en el manifest.

## Consecuencias

### Positivas
- Alarmas fiables tras reinicio sin necesidad de unlock previo.

### Negativas
- Las URIs a archivos del usuario (`content://...`) **no se resuelven pre-unlock**. Si una alarma usa un MP3 personal como tono y dispara pre-unlock, hay que tener fallback en `res/raw/`.
- Datos en device-protected storage no se respaldan con Backup & Restore por defecto — para Cue es OK, las alarmas se regeneran rápido.

### Neutrales
- El usuario no percibe la diferencia.

## Implementación

```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>

<application>
    <receiver
        android:name=".data.scheduler.BootCompletedReceiver"
        android:exported="true"
        android:directBootAware="true">
        <intent-filter>
            <action android:name="android.intent.action.LOCKED_BOOT_COMPLETED"/>
            <action android:name="android.intent.action.BOOT_COMPLETED"/>
        </intent-filter>
    </receiver>

    <receiver
        android:name=".data.scheduler.AlarmTriggerReceiver"
        android:exported="false"
        android:directBootAware="true"/>

    <service
        android:name=".data.ringer.AlarmRingService"
        android:foregroundServiceType="systemExempted"
        android:exported="false"
        android:directBootAware="true"/>
</application>
```

```kotlin
// di/DatabaseModule.kt
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CueDatabase {
        val deviceProtected = context.createDeviceProtectedStorageContext()
        return Room.databaseBuilder(
            deviceProtected,
            CueDatabase::class.java,
            "cue.db",
        ).build()
    }
}
```

```kotlin
// data/ringer/AlarmRinger.kt — fallback a res/raw/
fun start(toneUri: Uri) {
    try {
        player.setDataSource(context, toneUri)
    } catch (e: SecurityException) {
        // Pre-unlock: URIs externas no accesibles
        val fallback = Uri.parse("android.resource://${context.packageName}/${R.raw.default_alarm}")
        player.setDataSource(context, fallback)
    }
}
```

## Referencias

- [developer.android.com/privacy-and-security/direct-boot](https://developer.android.com/privacy-and-security/direct-boot)
- ADR-001 (scheduling), ADR-006 (audio fallback).
