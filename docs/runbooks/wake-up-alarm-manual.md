# Runbook: validación manual del despertador (feature 004)

**Target device**: POCO F5 con HyperOS.
**Pre-requisitos**:
- APK debug recompilada e instalada con feature 004.
- HyperOS toggles obligatorios activados (ver `hyperos-checklist.md`).
- Permiso de notificaciones concedido (Settings → Apps → Cauce → Notificaciones → activar).
- Permiso de "Notificaciones de pantalla completa" activado.
- Tener QR físico a mano (impreso, en pantalla de PC, etc.) — instrucciones en `qr-dismiss-manual.md`.

---

## Escenario 1 — Configurar el despertador la primera vez

1. Abre la app. Verás una tarjeta nueva arriba de las rutinas: **"Despertador — Desactivado"**.
2. Tap en el switch del despertador. Como aún no hay QR, debe abrir el dialog **"Registrar QR"** (mismo de feature 003).
3. Apunta la cámara al QR físico. Cuando lo detecte, confirma.
4. La tarjeta cambia a **"Despertador — 07:45 → 08:00 con QR"** y el switch queda ON.

**✅ Esperado**: switch ON, hora visible, no más prompts.

---

## Escenario 2 — Cambiar la hora del despertador

1. Tap en la tarjeta del despertador.
2. Aparece dialog con TimePicker.
3. Cambia a, ejemplo, 06:30.
4. La etapa 2 calculada debe mostrar 06:45.
5. Cierra el dialog.

**✅ Esperado**: tarjeta actualizada con la nueva hora. Etapa 2 calculada.

---

## Escenario 3 — Disparo manual vía adb (testing rápido)

Como las etapas son a las 7:45 y 8:00 reales, para probar sin esperar usa el comando de testing:

```bash
# Etapa 1 (suave):
adb shell am broadcast \
  -n com.tioben08.cue/.data.scheduler.AlarmTriggerReceiver \
  -a com.tioben08.cue.action.WAKEUP_STAGE_ONE

# Etapa 2 (dura con QR), 15 min después o forzada de inmediato:
adb shell am broadcast \
  -n com.tioben08.cue/.data.scheduler.AlarmTriggerReceiver \
  -a com.tioben08.cue.action.WAKEUP_STAGE_TWO
```

---

## Escenario 4 — Disparo natural etapa 1

1. Configura despertador a 2 minutos en el futuro.
2. Bloquea la pantalla.
3. Espera.

**✅ Esperado**:
- Suena audio (intensidad media).
- Notificación visible con título "Hora de despertar (suave)" + action button **"Apagar"**.
- NO se abre pantalla full-screen.
- Tap en "Apagar" → silencia y la notif desaparece.
- La etapa 2 sigue programada (verificable: NO se cancela).

---

## Escenario 5 — Etapa 2 dispara 15 min después

1. Continuando del Escenario 4 (etapa 1 ya pasada).
2. Esperar 15 min reales (o disparar manualmente etapa 2 vía adb).

**✅ Esperado**:
- Suena audio fuerte + vibración.
- Pantalla full-screen aparece sobre lock screen.
- Visor de cámara visible.
- Header dice "Despertador" + "Es hora de levantarte".
- Apuntar al QR registrado → silencia, pantalla cierra.
- Apuntar a un QR equivocado → "QR incorrecto" 2s, sigue.

---

## Escenario 6 — Ignorar etapa 1, etapa 2 dispara igual

1. Configurar despertador 2 min en el futuro.
2. Bloquear pantalla.
3. Cuando suene etapa 1, NO apagar (déjala sonar 30s o solo ignora).
4. Esperar 15 min (o forzar etapa 2 vía adb).

**✅ Esperado**:
- Etapa 1 sigue sonando hasta que llega etapa 2.
- Cuando dispara etapa 2: la 1 deja de sonar (audio cesa porque el FGS se reemplaza); inicia la 2 con full audio + full-screen + QR.
- Si no, al menos la 2 SIEMPRE dispara aunque la 1 no se haya apagado.

---

## Escenario 7 — Desactivar el despertador con etapa 1 sonando

1. Disparar etapa 1.
2. Mientras suena, ir a la app (tap en notif), abrir tarjeta del despertador, toggle OFF.

**✅ Esperado**:
- Audio cesa, notif desaparece.
- La etapa 2 NO suena.
- Tarjeta queda **"Desactivado"**.

---

## Escenario 8 — Migración legacy (solo si tenías Matutina con QR)

1. Pre-condición: en feature 003 tenías la rutina Matutina con `requires_qr=true`.
2. Actualizar APK (feature 004 instalada).
3. Abrir la app.

**✅ Esperado**:
- Despertador aparece en la tarjeta como **"07:45 → 08:00 con QR"** (default hora, QR migrado).
- Rutina Matutina pierde el flag de QR (vuelve a ButtonTap).
- Verificable via adb sqlite:
  ```
  adb shell "run-as com.tioben08.cue sqlite3 /data/user_de/0/com.tioben08.cue/databases/cauce.db 'SELECT * FROM wake_up_alarms; SELECT requires_qr FROM routines WHERE id=1;'"
  ```

---

## Checklist pre-merge

- [ ] Escenarios 1-8 pasan en POCO F5.
- [ ] La rutina Matutina sigue funcionando con ButtonTap (sin regresión).
- [ ] Las rutinas Mediodía/Caminata/Cena/Nocturna siguen funcionando idénticas.
- [ ] El despertador NO se ve afectado por el auto-abandono de rutinas (60min) — son flujos distintos.
- [ ] Reboot del device: las etapas se reprograman si sus horas aún no pasaron hoy.

Si todo pasa, lista para merge a main.
