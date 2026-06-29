# Feature Specification: Despertador en 2 etapas separado de rutina matutina

**Feature Branch**: `004-wake-up-alarm`

**Created**: 2026-06-29

**Status**: Draft

**Input**: User description: separar el concepto "Despertador" de la rutina matutina; despertador con 2 alarmas en cadena (suave + dura con QR); rutina matutina con pre-warning estándar.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Despertar gradual con 2 alarmas y QR físico (Priority: P1)

A las 7:45 suena la **etapa 1** del despertador: audio suave/medio (no estridente), pantalla NO se abre en full-screen, una notificación visible con un botón "Apagar". El usuario, semi-dormido, apaga con un tap. Se vuelve a acomodar. **15 minutos después**, a las 8:00, suena la **etapa 2**: audio fuerte + vibración + pantalla full-screen sobre el lock screen + **visor de cámara** para escanear el QR registrado. El usuario tiene que levantarse, caminar a donde pegó el QR y escanearlo para apagar. Una vez apagado el despertador, la rutina matutina arranca poco después como cualquier otra rutina (con pre-warning + ButtonTap).

**Why this priority**: Es la razón de existir de la feature. La fricción con QR ya funciona (feature 003) pero al unificar despertador y rutina matutina, el QR a las 8am exacta cae justo cuando el usuario está en sueño profundo. Necesita un "despertar suave" previo que rompa el sueño profundo antes de exigir la acción cognitiva del QR. Concepto respaldado por literatura de sleep inertia (a citar formalmente en research paralela).

**Independent Test**: Configurar un despertador con hora 7:45, gap 15min, QR registrado. Esperar/forzar disparo. Verificar que: (a) a las 7:45 suena audio suave con notif (no full-screen), (b) tap apaga etapa 1, (c) a las 8:00 suena audio fuerte + full-screen + visor QR exigible, (d) escanear el QR registrado apaga la etapa 2.

**Acceptance Scenarios**:

1. **Given** un despertador activado a las 7:45 con QR registrado, **When** llega la hora 7:45, **Then** suena audio suave + notificación visible con botón "Apagar". NO se abre pantalla full-screen.
2. **Given** la etapa 1 está sonando, **When** el usuario toca "Apagar" en la notificación, **Then** el audio cesa, la notificación desaparece, la etapa 2 SIGUE programada para las 8:00.
3. **Given** la etapa 1 está sonando, **When** el usuario la ignora completamente sin apagar, **Then** a los 15 min suena la etapa 2 de igual modo (no se cancela).
4. **Given** la hora actual es 8:00 y el despertador está activado, **When** dispara la etapa 2, **Then** suena audio fuerte + vibración + pantalla full-screen sobre lock screen + visor QR. NO hay botón "Apagar" simple — solo escanear QR.
5. **Given** la etapa 2 está sonando, **When** el usuario apunta la cámara al QR registrado, **Then** silencia inmediatamente. El despertador termina. La rutina matutina dispara su pre-warning según su configuración.
6. **Given** la etapa 2 está sonando, **When** el usuario apunta a un QR distinto, **Then** "QR incorrecto" 2s, sigue sonando.

---

### User Story 2 - Configurar el despertador (hora + QR + activación) (Priority: P1)

En la pantalla "Ahora" (o una sección dedicada) el usuario ve una **tarjeta del despertador** distinta de las rutinas. Ahí configura:
- Hora de la etapa 1 (ej: 7:45)
- QR que va a usar para apagar la etapa 2 (escaneo de registro, como en feature 003)
- Switch para activarlo/desactivarlo
- (El gap de 15 min entre etapas es fijo, no configurable en esta versión.)

**Why this priority**: Sin esta UI el despertador no es usable. Es prerequisito de US1.

**Independent Test**: Abrir la app, ver la tarjeta del despertador, tocar para configurarla. Cambiar hora a otra distinta, registrar un QR nuevo, activar el switch. Verificar persistencia al cerrar y abrir.

**Acceptance Scenarios**:

1. **Given** la app abierta en pantalla "Ahora", **When** el usuario observa la pantalla, **Then** ve una tarjeta del despertador separada de las rutinas, con la hora configurada y un switch on/off.
2. **Given** el usuario abre la configuración del despertador, **When** cambia la hora a una nueva, **Then** la nueva hora queda guardada y el scheduler reprograma las alarmas (etapa 1 y 2) para el nuevo horario.
3. **Given** el usuario activa el switch del despertador sin QR registrado, **When** intenta confirmar, **Then** la app pide registrar un QR primero (no se permite despertador activo sin QR).
4. **Given** el usuario desactiva el switch, **When** se confirma, **Then** ambas etapas se desprograman y no sonarán.

---

### User Story 3 - Rutina matutina arranca después con pre-warning normal (Priority: P2)

La rutina matutina queda **desacoplada** del despertador. Tiene su propio `triggerTime` (ej. 8:15), su propio `hasPrewarning = true` con offset (ej. 5 min), y dispara como cualquier otra rutina (Mediodía, Caminata, etc.):
- A las 8:10 suena el pre-warning (notif normal, no full-screen): "Rutina Matutina en 5 min".
- A las 8:15 dispara el cue de la rutina con ButtonTap normal (no QR — el QR ya fue del despertador).
- Posponer 5 min UNA vez disponible (feature 003 update).
- Sin la fricción del paso "Levantarme" — porque ya estás levantado por el despertador.

**Why this priority**: Es consecuencia de US1+US2. Sin esto la rutina matutina sigue fusionada al despertar. Sin embargo, técnicamente la rutina ya funciona — solo necesita cambios de configuración (sacar el QR si lo tenía, ajustar la hora). Por eso es P2: es ajuste, no creación.

**Independent Test**: Una vez configurado el despertador (US2), verificar que la rutina Matutina ya no tiene QR activado (se quitó automáticamente en migración) y que su pre-warning + cue normales funcionan a la hora configurada.

**Acceptance Scenarios**:

1. **Given** un despertador activado con QR a las 7:45 y rutina Matutina con triggerTime 8:15, **When** el usuario completa la etapa 2 del despertador a las 8:01, **Then** a las 8:10 (5 min antes de Matutina) suena notif de pre-warning normal. A las 8:15 dispara la Matutina con ButtonTap normal.
2. **Given** una rutina Matutina que en feature 003 tenía QR activado, **When** se aplica la migración de feature 004, **Then** el QR se mueve al despertador (etapa 2) y la rutina Matutina pierde el flag `requiresQr` (vuelve a ButtonTap).
3. **Given** la rutina Matutina está sonando con ButtonTap, **When** el usuario toca "Posponer 5 min", **Then** funciona el flujo de feature 003 update (posponer 1 vez, reprograma).

---

### Edge Cases

- **El usuario apaga la etapa 1 y se duerme de nuevo**: la etapa 2 SIGUE programada y suena de igual modo a los 15 min. Apagar la etapa 1 NO cancela la etapa 2.
- **El usuario ignora la etapa 1 completamente**: a los 15 min suena la etapa 2 igual. La etapa 1 se "auto-desprograma" cuando dispara la 2 (deja de sonar / la notif persistente se elimina si quedó visible).
- **El usuario apaga la etapa 2 (escanea QR) ANTES de que la etapa 1 haya sonado**: imposible — la etapa 2 no está disponible para escanear hasta que llega su hora.
- **La rutina Matutina dispara antes de que el usuario complete la etapa 2**: la rutina entra en `WaitingTurn` (el despertador NO es un Routine pero se comporta como rutina activa para fines de overlap). Cuando el despertador termina, dispatch la Matutina vía handover (mecanismo de feature 002).
- **Apagón / reboot entre etapa 1 y etapa 2**: al boot, el `BootCompletedReceiver` reprograma las alarmas pendientes. La etapa 2 vuelve a programarse si su hora aún no pasó.
- **El usuario cambia la hora del despertador mientras una etapa está sonando**: se ignora el cambio hasta que termine el ciclo actual. La nueva hora aplica desde el siguiente día.
- **Fines de semana**: el despertador suena igual todos los días (un solo schedule). Activar/desactivar por día queda fuera de scope (feature posterior).
- **El usuario desactiva el switch del despertador con la etapa 1 sonando**: se silencia inmediatamente la etapa 1 y se cancela la etapa 2.
- **Permiso de cámara revocado al disparar la etapa 2**: misma recuperación de feature 003 — prompt con CTA a Settings + botón de emergencia tras 60s.

## Requirements *(mandatory)*

### Functional Requirements

**Concepto Despertador**

- **FR-001**: El sistema DEBE permitir configurar UN despertador con hora de inicio (etapa 1), QR de etapa 2, y switch on/off.
- **FR-002**: La hora de etapa 2 DEBE ser exactamente 15 minutos después de la etapa 1 (fijo en esta versión, no configurable).
- **FR-003**: El despertador DEBE soportar activarse/desactivarse independientemente de las rutinas.
- **FR-004**: El sistema NO DEBE permitir activar el despertador sin un QR registrado.

**Etapa 1**

- **FR-005**: La etapa 1 DEBE sonar audio de intensidad media + mostrar una notificación visible con botón "Apagar". NO DEBE abrir pantalla full-screen.
- **FR-006**: Al tocar "Apagar" en la etapa 1, el audio cesa y la notificación desaparece. La etapa 2 SIGUE programada.
- **FR-007**: Si la etapa 1 no se apaga, debe silenciarse automáticamente cuando dispara la etapa 2 (no quedan dos audios sonando).

**Etapa 2**

- **FR-008**: La etapa 2 DEBE sonar audio de alta intensidad + vibración + abrir pantalla full-screen sobre lock screen.
- **FR-009**: La etapa 2 DEBE mostrar el visor de cámara (igual flow de feature 003) y NO DEBE estar disponible un botón "Apagar" simple. El único modo de apagado es escanear el QR registrado.
- **FR-010**: Si el QR escaneado coincide con el registrado, la etapa 2 se silencia inmediatamente y el despertador termina.
- **FR-011**: Si el QR escaneado no coincide, mostrar "QR incorrecto" 2s y seguir escaneando.
- **FR-012**: Tras 60 segundos sin escaneo exitoso, debe aparecer el botón de emergencia "No puedo escanear" (igual fallback de feature 003).

**Rutina matutina (desacople)**

- **FR-013**: La rutina Matutina DEBE tener su `triggerTime` propio configurable independiente del despertador.
- **FR-014**: La rutina Matutina DEBE soportar `hasPrewarning = true` con offset propio.
- **FR-015**: La rutina Matutina al disparar DEBE usar ButtonTap (no QR) — el dismiss por QR es responsabilidad exclusiva del despertador en esta versión.
- **FR-016**: La rutina Matutina DEBE soportar el "posponer 5 min 1 vez" del feature 003 update como cualquier otra rutina.

**Migración desde feature 003**

- **FR-017**: Al actualizar a la versión con feature 004, si la rutina Matutina tenía `requiresQr = true`, el QR se DEBE migrar automáticamente al despertador (etapa 2) y la rutina Matutina DEBE quedar con `requiresQr = false`.
- **FR-018**: Si no había QR en Matutina, el despertador queda con `isEnabled = false` y el usuario debe configurarlo manualmente para activarlo.

**Persistencia y reboot**

- **FR-019**: La configuración del despertador DEBE persistir entre arranques de la app.
- **FR-020**: Tras un reboot del dispositivo, el sistema DEBE reprogramar la etapa 1 y la etapa 2 pendientes si sus horas aún no han pasado en el día actual.

**UI**

- **FR-021**: La pantalla "Ahora" DEBE mostrar una tarjeta del despertador separada de las rutinas, con su hora, estado on/off, y acceso a configuración.
- **FR-022**: La configuración del despertador DEBE permitir cambiar la hora de etapa 1, registrar/cambiar el QR, y activar/desactivar.

### Key Entities

- **Despertador (nuevo)**: entidad independiente de `Routine`. Atributos: hora de etapa 1, gap a etapa 2 (fijo en 15 min), payload del QR, flag de activación. **No tiene pasos** — su único propósito es sonar y apagarse vía QR. Un solo despertador activo en el sistema.
- **Routine (sin cambios estructurales)**: la rutina Matutina pierde el flag `requiresQr` post-migración, pero la estructura del modelo no cambia respecto a feature 003. Sigue siendo una rutina con pasos, dismiss method, etc.
- **WakeUpStage (nuevo, sealed)**: representa "etapa 1" o "etapa 2" del despertador para diferenciar el comportamiento del scheduler y el ringer (audio suave vs duro, sin full-screen vs full-screen con QR).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El usuario completa el flujo de configuración inicial del despertador (hora + QR + activar) en menos de 90 segundos a partir de la primera vez que abre la pantalla del despertador.
- **SC-002**: Tras 30 días de uso con despertador activado, la tasa de "etapa 2 apagada con QR escaneado" supera el 80% de las mañanas en que el despertador disparó (mide que el QR sigue siendo viable después del despertar suave inicial).
- **SC-003**: La tasa de "snooze ilegítimo" (usuario ignora etapa 1 + etapa 2 + emergencia) es menor al 10% de las mañanas (mide que el doble cue funciona).
- **SC-004**: El usuario reporta subjetivamente que "el despertar es más natural con la etapa 1 suave" — verificable mediante feedback continuo del usuario único.
- **SC-005**: Cero regresiones en rutinas no-matutinas (Mediodía, Caminata, Cena, Nocturna): el flujo actual de ButtonTap + posponer + auto-abandono sigue idéntico.
- **SC-006**: La rutina Matutina post-migración funciona con ButtonTap normal sin que el usuario tenga que reconfigurar nada manualmente.

## Assumptions

- **Asunción 1 — Sleep inertia justifica la etapa 1 suave** ✅ **CONFIRMADA POR RESEARCH**: Hilditch et al. 2017 ([PMC6710480](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710480/)) documentan que la sleep inertia se disipa a baseline en ~30 min y que el deterioro cognitivo inmediato al despertar es *peor que tras una noche completa de privación de sueño*. Exigir QR a las 7:45 cuando recién te despiertas equivale a pedir una tarea cognitiva en un estado severamente impaired. La etapa 1 actúa como "alerta de despertar" sin exigir acción cognitiva; la etapa 2 espera 15 min para que el sueño profundo se rompa antes de exigir QR. Ver `docs/research/habit-science-findings.md` para detalles.
- **Asunción 2 — Gap fijo de 15 minutos** ✅ **DEFENDIDA POR RESEARCH**: 15 min está en el rango bajo del periodo de disipación de sleep inertia (15-30 min según Hilditch 2017 y PMC9804954). Es defendible y conservador. Si en uso real el usuario reporta que aún no logra escanear el QR a los 15 min, una feature posterior puede subirlo a 20-25 min. NO se hace configurable en esta versión para mantener simple.
- **Asunción 3 — Un solo despertador**: el modelo asume que el usuario tiene UNA hora de despertar habitual. No hay "despertador para días de semana" + "despertador para fines de semana". Si se necesita, es feature posterior.
- **Asunción 4 — Etapa 1 sin full-screen es deliberado**: el principio es que la etapa 1 no exige presencia consciente — solo te saca del sueño profundo. Por eso es notif sonora + botón en notif, NO full-screen agresivo. El full-screen agresivo está reservado a la etapa 2.
- **Asunción 5 — El despertador se comporta como rutina activa para overlap**: si la rutina Matutina (8:15) intenta dispararse mientras la etapa 2 del despertador (8:00) sigue sonando porque el usuario no escaneó el QR, la Matutina entra a WaitingTurn como lo haría con otra rutina Running. Tras escanear el QR (despertador termina), se dispatcha la Matutina vía handover.
- **Asunción 6 — La rutina Matutina post-migración mantiene su `triggerTime`**: la migración NO cambia la hora de la Matutina (sigue siendo la que el usuario tenía). Lo único que cambia es: pierde QR + recomienda mover su trigger a 8:15 (o lo que el usuario decida) si quiere alineación con el nuevo despertador.
- **Asunción 7 — Compatibilidad con feature 003**: todo el flujo de QR (registro, escaneo, validación exact-match, fallback emergencia 60s) se reusa del feature 003. NO se duplica código. El despertador "consume" el QR via la misma infraestructura.
- **Asunción 8 — Auto-abandono de feature 003 NO aplica al despertador**: el despertador no es una rutina con pasos. Si el usuario ignora completamente las 2 etapas, ambas dejan de sonar al pasar su ventana de tiempo (la etapa 1 al disparar la 2; la etapa 2 cuando el usuario pulse emergencia o pasen X horas sin acción — definir el umbral en clarificación).
- **Asunción 9 — Reuso de canal `routines_cue_ringing`**: la etapa 2 usa el canal HIGH con FSI que ya se creó en feature 003. La etapa 1 usa un canal nuevo `wakeup_stage_one` de importancia MEDIA-HIGH (necesita sonar y mostrar notif visible pero NO full-screen).
