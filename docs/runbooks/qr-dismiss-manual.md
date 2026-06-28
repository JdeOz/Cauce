# Runbook: Verificación manual de QR Dismiss (feature 003)

**Target device**: POCO F5 con HyperOS.
**Por qué**: Principio III de la constitución exige verificación manual del path crítico de alarma. Esta feature lo toca añadiendo `QrScan` como dismiss method.

**Pre-requisitos antes de empezar**:

- APK debug compilada y reinstalada con los cambios de feature 003.
- HyperOS toggles obligatorios ya activados (ver `hyperos-checklist.md`).
- Tener a mano un QR físico — generado con `python -c "import qrcode; qrcode.make('test123').save('test.png')"`, impreso desde el celular, o de un envase/libro a mano. Lo importante: que sea estable y visible.

---

## Escenario 1 — Activar el toggle QR en una rutina

1. Abre la app. Ve a "Rutinas" → toca una rutina cualquiera (ej. Matutina).
2. Verifica que aparece la sección **"Requerir QR para apagar"** con un switch desactivado por defecto.
3. Activa el switch.
4. La app pide permiso de cámara (primera vez) → concede.
5. Se abre el dialog **"Registrar QR"** con visor de cámara activo.
6. Apunta al QR físico. Cuando lo detecta, muestra "QR detectado: <preview truncada>".
7. Toca **Confirmar**.
8. El dialog se cierra. La sección ahora muestra "Activado — escanea el QR registrado para apagar el cue" + preview del payload + botón "Cambiar QR".

**✅ Esperado**: switch queda activado; payload visible en preview; botón "Cambiar QR" disponible.

---

## Escenario 2 — Dispara el cue con QR activado

1. Editar la hora de trigger de la rutina configurada en Escenario 1 a 1-2 minutos en el futuro (vía toggle on/off o esperar la hora natural).
2. Bloquear la pantalla del POCO F5.
3. Esperar a que suene la alarma.

**✅ Esperado**:
- Pantalla full-screen aparece SOBRE el lock screen.
- Audio + vibración activos.
- En lugar del botón "Ya lo hice" hay un **visor de cámara** con el mensaje "Escanea el QR para apagar".
- Header arriba muestra nombre de rutina + título del paso.
- Los botones de **posponer (5/10/15 min)** y **saltar** siguen disponibles abajo.

---

## Escenario 3 — Escanear el QR correcto apaga el cue

1. (Continuando Escenario 2) Apunta la cámara al QR registrado.

**✅ Esperado**:
- Apenas la cámara reconoce el QR, el audio + vibración cesan.
- La pantalla avanza al siguiente paso de la rutina (botón "Ya lo hice" normal vuelve).

---

## Escenario 4 — Escanear un QR distinto NO apaga

1. Generar otro QR con contenido distinto (`"otro"`).
2. Disparar el cue.
3. Apuntar al QR equivocado.

**✅ Esperado**:
- Snackbar "QR incorrecto" aparece por 2s.
- Audio + vibración siguen sonando.
- Apuntar al QR correcto → apaga.

---

## Escenario 5 — Posponer sin escanear

1. Disparar el cue.
2. Tocar **Posponer 5 min** (sin escanear).

**✅ Esperado**:
- Posponer funciona sin pedir QR.
- Cue silencia, ventana se minimiza.
- Tras 5 minutos vuelve a sonar (full-screen + visor QR de nuevo).

---

## Escenario 6 — Pasos posteriores al cue NO requieren QR (FR-015)

1. Disparar el cue con QR.
2. Escanear el QR correcto → avanza al paso 2.
3. En el paso 2 verificar que hay botón "Ya lo hice" normal — no visor.

**✅ Esperado**: solo el primer paso (cue) requiere QR. Pasos siguientes son botones normales.

---

## Escenario 7 — Cambiar el QR registrado

1. Detalle de rutina con QR ya configurado.
2. Tocar **Cambiar QR**.
3. Dialog reabre. Escanear un QR diferente. Confirmar.
4. Disparar el cue.
5. Apuntar al QR viejo → "QR incorrecto".
6. Apuntar al QR nuevo → apaga.

**✅ Esperado**: el QR anterior deja de ser válido inmediatamente tras confirmar el nuevo.

---

## Escenario 8 — Desactivar el toggle borra la asociación

1. Detalle de rutina con QR activado.
2. Tocar el switch para desactivar.
3. Volver atrás y reabrir el detalle.

**✅ Esperado**: switch sigue desactivado; sin preview de payload. La rutina vuelve a `ButtonTap` (botón "Ya lo hice" en el cue).

---

## Escenario 9 — Permiso de cámara revocado entre uso (FR-016)

1. Activar QR en una rutina (Escenario 1).
2. Settings de Android → Apps → Cue → Permisos → CAMERA → Denegar.
3. Disparar el cue.

**✅ Esperado**:
- En vez de visor, aparece un Card "Esta rutina requiere cámara" + botón **"Abrir configuración"**.
- Tocar el botón abre Settings de la app en HyperOS.
- Conceder el permiso, volver a la app → cue sigue activo, ahora el visor abre.

---

## Escenario 10 — QR ilegible / cámara tapada → botón emergencia tras 60s (FR-017, FR-018)

1. Disparar el cue.
2. Tapar la cámara con la mano (o apuntar a una pared lisa sin QR).
3. Esperar **60 segundos** sin éxito.

**✅ Esperado**:
- Tras 60s aparece el botón **"No puedo escanear"** abajo del visor.
- Tocar el botón → cue silencia, avanza al siguiente paso.
- La ejecución queda marcada con `emergency_dismiss = 1` en DB. Verificable vía adb:
  ```
  adb shell "run-as com.tioben08.cue sqlite3 /data/user_de/0/com.tioben08.cue/databases/cauce.db 'SELECT id, emergency_dismiss FROM routine_executions ORDER BY id DESC LIMIT 5;'"
  ```

---

## Escenario 11 — Migración Room v1 → v2 sin perder datos (FR-022)

**Solo si vienes de una build pre-feature-003 con datos reales**:

1. Antes de instalar la APK nueva, anotar cuántas rutinas y ejecuciones tenías.
2. Instalar APK nueva (con migración v1→v2 incluida en `MIGRATION_1_2`).
3. Abrir la app.

**✅ Esperado**: todas las rutinas y ejecuciones existentes siguen ahí. Ninguna tiene QR activado (default `requires_qr=0`). El cue sigue funcionando con `ButtonTap` para todas ellas como antes.

Si la migración falla, la app crashea al boot con `IllegalStateException: Migration didn't properly handle: ...` — eso indica bug en `MIGRATION_1_2`.

---

## Checklist final pre-merge

- [ ] Escenarios 1-11 pasan en POCO F5.
- [ ] Sin regresiones en rutinas sin QR (siguen funcionando con `ButtonTap`).
- [ ] Permiso CAMERA solicitado solo on-demand (no aparece en onboarding) — ADR-021.
- [ ] El cue no se queda atascado en ningún escenario (siempre hay salida: QR válido, posponer, saltar, o emergencia tras 60s).
- [ ] Migración Room v1→v2 sin pérdida de datos.

Si alguno falla, no mergear y abrir bug.
