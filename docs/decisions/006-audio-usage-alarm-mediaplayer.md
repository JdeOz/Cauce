# ADR-006: Audio con `USAGE_ALARM` reproducido por `MediaPlayer` (no ExoPlayer)

**Estado:** Aceptada
**Fecha:** 2026-05-25

## Contexto

La alarma de Cue debe sonar **aun si el teléfono está en silencio** o en Do Not Disturb. Y debe poder reproducir:

- Tonos del sistema (URIs `content://media/internal/audio/...`).
- MP3 que el usuario importe vía SAF (`content://com.android.externalstorage/...`).
- Recursos `res/raw/` como fallback si la URI guardada falla.

Hay dos players candidatos en 2026:

1. **`android.media.MediaPlayer`** — clásico, viene en el SDK.
2. **`androidx.media3:media3-exoplayer`** — moderno, recomendado para apps de música.

Para apps de alarma específicamente, hay un detalle crítico: **desde Android 15, ExoPlayer falla con `FileNotFoundException: Direct file access no longer supported` al intentar leer ringtones del sistema** (`content://media/internal/audio/...`). ExoPlayer no soporta el flujo `ContentResolver` necesario. AOSP DeskClock usa MediaPlayer.

## Decisión

`AlarmRingService` reproduce el tono con `android.media.MediaPlayer`, configurado con `AudioAttributes(USAGE_ALARM, CONTENT_TYPE_SONIFICATION)`. NO se usa Media3/ExoPlayer en ninguna parte del proyecto.

## Razones

1. **ExoPlayer está roto para ringtones desde Android 15.** El target de Cue es Android 14+ y queremos soportar Android 15+ — usar ExoPlayer sería romper el caso de uso principal.
2. **`USAGE_ALARM` bypasea silencio y DND** (salvo que el usuario silencie alarmas en DND explícitamente — eso lo respetamos).
3. **MediaPlayer es lo que usa AOSP DeskClock.** Si Google usa esto en su propia app de reloj/alarma, es la referencia.

## Consecuencias

### Positivas
- Compatibilidad con ringtones del sistema en cualquier versión.
- `USAGE_ALARM` da el bypass de silencio sin tocar volúmenes manualmente.

### Negativas
- MediaPlayer es API vieja (estilo Java callbacks). Hay que envolverlo con cuidado en una clase Kotlin idiomática.
- No tenemos crossfade, gapless playback ni otras features avanzadas — pero tampoco las necesitamos.

### Neutrales
- Si en el futuro alguien quiere usar Media3 para *otro* propósito (preview en UI?), habrá dos players en el proyecto. Aceptamos eso si llega.

## Implementación

```kotlin
class AlarmRinger(private val context: Context) {
    private var player: MediaPlayer? = null

    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun start(toneUri: Uri) {
        stop()
        player = MediaPlayer().apply {
            setAudioAttributes(attrs)
            try {
                setDataSource(context, toneUri)
            } catch (e: IOException) {
                // Fallback al ringtone por defecto en res/raw/
                setDataSource(context, defaultAlarmFallbackUri())
            }
            isLooping = true
            prepare()
            start()
        }
    }

    fun stop() {
        player?.apply { if (isPlaying) stop(); release() }
        player = null
    }
}
```

## Referencias

- [developer.android.com/reference/android/media/AudioAttributes](https://developer.android.com/reference/android/media/AudioAttributes)
- [Android 15 file URI restrictions](https://developer.android.com/about/versions/15/behavior-changes-15)
- ADR-002 (FGS), ADR-003 (AlarmRingActivity).
