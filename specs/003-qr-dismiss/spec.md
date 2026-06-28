# Feature Specification: QR Dismiss — apagar el cue con fricción física

**Feature Branch**: `003-qr-dismiss`

**Created**: 2026-06-26

**Status**: Draft

**Input**: User description: "Apagar el cue de una rutina (audio + vibración + pantalla full-screen) requiere escanear un QR específico previamente registrado por el usuario para esa rutina."

## Clarifications

### Session 2026-06-26

- Q: ¿Cómo se compone la pantalla full-screen cuando hay QR activo (visor de cámara vs contenido del paso)? → A: Visor de cámara ocupa el 70-80% inferior de la pantalla con un header mínimo encima mostrando el nombre de la rutina y el título del paso. Mantiene contexto sin estorbar al escaneo.
- Q: ¿Cuándo se solicita el permiso de cámara (onboarding general vs on-demand)? → A: On-demand al activar el toggle "Requerir QR" por primera vez en cualquier rutina. NO se añade al onboarding inicial — usuarios que no usen QR nunca ven la solicitud.
- Q: ¿Cuántos segundos debe esperar el cue antes de mostrar el botón de emergencia "No puedo escanear"? → A: 60 segundos. Confirmado el umbral tentativo de la Asunción 7 — patrón anti-snooze estándar, suficiente para romper sueño profundo y salir de la cama.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Despertar requiriendo QR físico fuera de la cama (Priority: P1)

El usuario configura su rutina matutina con un QR como llave de apagado. Pega físicamente el QR en otro lugar de la casa (cocina, baño, junto al cepillo de dientes). A las 8am suena el cue: audio, vibración y pantalla full-screen. En vez del botón "Ya lo hice", la pantalla muestra un visor de cámara con el mensaje "Escanea el QR para apagar". El cue no se apaga hasta que la cámara reconoce un QR cuyo contenido coincide exactamente con el registrado. Eso obliga al usuario a levantarse, caminar al lugar del QR y escanearlo — momento en el cual ya está fuera de la cama y mucho menos propenso a volver a dormirse.

**Why this priority**: Es la razón de existir de la feature. El feedback real de semanas de uso fue: "el botón de cancelar es trivialmente fácil, lo aprieto medio dormido y me vuelvo a dormir". Sin este escenario, la feature no existe.

**Independent Test**: Configurar una rutina con QR activado, dispararla en condiciones reales (alarma matutina), confirmar que ningún QR distinto al registrado apaga el cue y que el QR registrado sí lo hace. Verificable sin el resto de variantes (rutinas no-matutinas, edición, etc.).

**Acceptance Scenarios**:

1. **Given** una rutina con QR activado y QR-llave registrado, **When** suena el cue y el usuario apunta la cámara al QR registrado, **Then** el cue se silencia inmediatamente (audio + vibración + wake lock liberados) y la rutina continúa al siguiente paso como en el flujo normal.
2. **Given** una rutina con QR activado, **When** suena el cue y el usuario apunta la cámara a un QR distinto al registrado, **Then** el cue sigue sonando, la pantalla muestra "QR incorrecto, intenta de nuevo" durante 2s y vuelve al estado de escáner.
3. **Given** una rutina con QR activado, **When** suena el cue, **Then** el botón "Ya lo hice" no está disponible (no existe escape por tap directo).
4. **Given** una rutina con QR activado, **When** suena el cue y el usuario decide posponer, **Then** los botones de posponer (5/10/15 min) siguen funcionando sin requerir QR — el QR sólo bloquea el apagado definitivo.

---

### User Story 2 - Configurar QR como llave de apagado al crear/editar rutina (Priority: P1)

Al editar el detalle de una rutina aparece un toggle "Requerir QR para apagar". Por defecto está apagado (compatibilidad con las rutinas existentes que siguen usando botón). Al activarlo, la app abre el escáner de cámara y pide al usuario que apunte al QR que quiere usar como llave para esa rutina. Cuando se reconoce un QR, la app muestra una vista previa ("QR registrado: contenido detectado") y pide confirmar. Tras confirmar, el contenido textual del QR queda asociado a la rutina. El usuario puede después editar la rutina para rescanear (cambiar de QR) o desactivar el toggle (volver a botón).

**Why this priority**: Sin configuración no hay feature. Es prerequisito del Story 1.

**Independent Test**: Crear o editar una rutina, activar el toggle, escanear cualquier QR, confirmar que queda guardado. Editar de nuevo y confirmar que rescanear otro QR reemplaza el anterior; que desactivar el toggle elimina la asociación.

**Acceptance Scenarios**:

1. **Given** una rutina sin QR configurado, **When** el usuario activa "Requerir QR para apagar" en el detalle, **Then** la app pide permiso de cámara (si no está concedido) y abre el escáner de registro.
2. **Given** el escáner de registro está abierto, **When** el usuario apunta a un QR legible, **Then** la app captura el contenido, lo muestra como vista previa truncada (ej. primeros 40 caracteres) y ofrece "Confirmar" / "Reescanear" / "Cancelar".
3. **Given** un QR ha sido confirmado, **When** el usuario sale del detalle, **Then** la rutina queda con QR activado y guarda el contenido textual asociado.
4. **Given** una rutina con QR registrado, **When** el usuario reabre el detalle y pulsa "Cambiar QR", **Then** vuelve a abrir el escáner y un nuevo escaneo reemplaza al anterior (el QR viejo deja de ser válido inmediatamente).
5. **Given** una rutina con QR registrado, **When** el usuario desactiva el toggle, **Then** la asociación se borra y la rutina vuelve al modo botón estándar.

---

### User Story 3 - Recuperación cuando falta permiso de cámara o el QR no se reconoce (Priority: P2)

El cue ya está sonando y la cámara no puede leer el QR — porque el permiso de cámara fue revocado entre configuración y ejecución, o porque el QR está dañado/sucio/iluminado pésimamente. El usuario necesita un escape razonable que no vacíe el sentido de la feature. La app ofrece un **botón de emergencia visible tras 60 segundos** de cue activo sin escaneo exitoso, etiquetado como "No puedo escanear" — apaga el cue pero queda registrado en el historial de la rutina como "apagado sin QR (emergencia)". Esto evita que el usuario quede atrapado, sin diluir el incentivo: el botón sólo aparece tras 60s, suficiente para que el sueño se rompa y la cama deje de ser opción.

**Why this priority**: Edge case crítico para que la feature no rompa el uso real. Si la única salida es escanear y el QR no se ve, la app queda sonando para siempre.

**Independent Test**: Disparar el cue con permiso de cámara revocado; confirmar que la app pide el permiso y, si el usuario lo niega, el botón de emergencia aparece tras 60s. Apuntar a un QR ilegible durante 60s+ y confirmar que el botón también aparece.

**Acceptance Scenarios**:

1. **Given** una rutina con QR activado y el permiso de cámara revocado, **When** suena el cue, **Then** la pantalla full-screen muestra un prompt "Esta rutina requiere cámara — concede el permiso para escanear el QR" con botón directo a settings de la app.
2. **Given** el cue está sonando con el escáner abierto y el QR no es legible, **When** transcurren 60 segundos sin escaneo exitoso, **Then** aparece un botón secundario "No puedo escanear" debajo del visor.
3. **Given** el botón de emergencia aparece, **When** el usuario lo pulsa, **Then** el cue se apaga, la rutina continúa al siguiente paso y la ejecución queda marcada en el historial como "apagado en emergencia (sin QR)".
4. **Given** el permiso de cámara fue concedido durante el registro pero luego se revocó, **When** se intenta disparar el cue, **Then** el usuario ve el prompt de permisos antes que el visor (no queda atrapado sin opción).

---

### Edge Cases

- **Cámara ocupada por otra app**: si el sistema bloquea el acceso a la cámara (otra app la tiene tomada en exclusiva), el escáner muestra "Cámara no disponible — cierra la app que la esté usando" junto al botón de emergencia tras 60s.
- **Rutina con QR activado pero contenido del QR perdido en migración / corrupción de DB**: si una rutina tiene `requireQr = true` pero `qrPayload` vacío o null, el cue trata la rutina como sin-QR (fallback a botón) y registra un evento de inconsistencia en logs para diagnóstico. El usuario debe re-registrar el QR al ver el detalle de la rutina.
- **El mismo QR físico se reutiliza para varias rutinas**: permitido sin advertencia. La app sólo compara el contenido textual decodificado contra el guardado por rutina. Si dos rutinas guardaron el mismo contenido, ambas aceptan el mismo QR.
- **QR muy largo (URL con query params extensos, JSON pesado)**: el contenido se guarda sin truncar. Match siempre es exact-match completo. La vista previa en UI sí trunca a 40 caracteres + "…".
- **Múltiples QRs en la cámara al mismo tiempo**: si la cámara detecta varios códigos simultáneamente, se evalúa cada uno y se acepta el primero que haga match; si ninguno hace match se muestra "QR incorrecto" y se sigue escaneando.
- **Cue en background (notificación) mientras el escáner está abierto en foreground**: el escaneo solo funciona con la pantalla full-screen activa. Si el usuario minimizó y vuelve por la notificación, la pantalla full-screen se reanuda con el escáner.
- **Overlap de rutinas con QR**: si dos rutinas con QR activado se solapan, se mantiene la regla actual de "una activa, la otra a WaitingTurn"; al dispatchear la siguiente, su pantalla full-screen abre su propio escáner exigiendo su propio QR.

## Requirements *(mandatory)*

### Functional Requirements

**Configuración de la rutina**

- **FR-001**: El detalle de cada rutina DEBE mostrar un toggle "Requerir QR para apagar". Por defecto está desactivado.
- **FR-002**: Al activar el toggle desde un estado desactivado, el sistema DEBE abrir un flujo de registro de QR (escáner de cámara) antes de guardar el cambio.
- **FR-003**: El flujo de registro DEBE solicitar el permiso de cámara si no está concedido y abortar el cambio si el usuario lo niega (el toggle vuelve a desactivado). El permiso se pide ON-DEMAND aquí, NO se añade al onboarding inicial — usuarios que nunca activen QR jamás ven esta solicitud.
- **FR-004**: Durante el registro, el sistema DEBE mostrar una vista previa del contenido del QR detectado (texto truncado a un máximo de 40 caracteres con elipsis) y exigir confirmación explícita del usuario antes de persistir.
- **FR-005**: El sistema DEBE persistir el contenido textual completo del QR registrado asociado a la rutina, sin truncamiento ni transformación.
- **FR-006**: El usuario DEBE poder cambiar el QR de una rutina ya configurada mediante una acción "Cambiar QR" en el detalle, que reabre el flujo de registro y reemplaza el contenido anterior al confirmar.
- **FR-007**: El usuario DEBE poder desactivar el toggle, lo cual elimina la asociación QR-rutina y revierte el método de apagado a botón estándar.

**Flujo de cue con QR activo**

- **FR-008**: Cuando una rutina con QR activado dispare su cue, la pantalla full-screen DEBE mostrar el visor de cámara ocupando el 70-80% inferior de la pantalla, con un header mínimo encima que muestre el nombre de la rutina y el título del paso. El botón "Ya lo hice" queda reemplazado por el visor.
- **FR-009**: El visor DEBE decodificar QRs continuamente mientras el cue esté activo y la pantalla esté visible.
- **FR-010**: El sistema DEBE comparar el contenido decodificado de cada QR detectado contra el contenido registrado para esa rutina mediante igualdad exacta (case-sensitive, byte-for-byte).
- **FR-011**: Si la comparación coincide, el sistema DEBE silenciar el cue de la rutina activa (audio + vibración + wake lock) y avanzar al flujo normal de pasos sin interacción adicional.
- **FR-012**: Si la comparación no coincide, el sistema DEBE mostrar un mensaje "QR incorrecto" durante 2 segundos sin silenciar el cue, y continuar escaneando.
- **FR-013**: El botón "Ya lo hice" NO DEBE estar disponible en el cue cuando la rutina requiere QR.
- **FR-014**: Las opciones de posponer (5/10/15 min) DEBEN seguir disponibles sin requerir escaneo de QR.
- **FR-015**: Las opciones de saltar paso para pasos posteriores al cue DEBEN seguir disponibles sin requerir QR — el bloqueo por QR solo aplica al primer paso (el cue).

**Recuperación y fallbacks**

- **FR-016**: Si el permiso de cámara está revocado al momento de disparar el cue, la pantalla full-screen DEBE mostrar un prompt explicativo con acción directa para conceder el permiso, antes de cualquier intento de escaneo.
- **FR-017**: Si transcurren 60 segundos de cue activo sin escaneo exitoso, el sistema DEBE mostrar un botón secundario "No puedo escanear" debajo del visor.
- **FR-018**: Al pulsar "No puedo escanear", el sistema DEBE silenciar el cue, avanzar al flujo normal de pasos y marcar la ejecución de esa rutina con un flag de "apagado en emergencia (sin QR)" persistido en el historial.
- **FR-019**: Si una rutina tiene `requireQr = true` pero el contenido registrado está ausente o vacío (estado inconsistente), el sistema DEBE degradar al método de botón estándar y registrar el evento en logs internos para diagnóstico.

**Modelo de datos y arquitectura**

- **FR-020**: El método de apagado DEBE modelarse como una variante adicional del `DismissMethod` existente, manteniendo la sealed interface ya definida en el dominio.
- **FR-021**: El campo que asocia el QR a la rutina DEBE diseñarse de manera que mover esta asociación a nivel de paso (Step) en una feature futura solo requiera trasladar la columna sin rediseño del flujo de validación.
- **FR-022**: Las rutinas existentes sin esta configuración DEBEN seguir funcionando exactamente igual que antes (default toggle = OFF, sin cambios visibles para el usuario que no opte por la feature).

### Key Entities

- **Routine (extendida)**: añade dos atributos relacionados con QR — un flag de "requiere QR para apagar" y un contenido textual de QR registrado (cuando el flag está activo). El contenido es opaco para la app: cualquier string decodificable de un QR es válido. La asociación cuelga hoy de la rutina; el modelado prepara su futuro traslado al nivel de Step.
- **DismissMethod (extendido)**: la sealed interface ya existente del dominio gana una variante adicional `QrScanDismiss` con el contenido esperado del QR. La variante actual `ButtonDismiss` permanece sin cambios y sigue siendo el default.
- **RoutineExecution (extendida)**: añade un flag opcional "apagado en emergencia (sin QR)" para los casos donde el usuario invocó el botón de fallback de 60s. Útil para que el historial refleje cuándo el incentivo de la feature fue eludido por necesidad.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Tras 30 días de uso con QR activado en la rutina del despertador, la tasa de completado del primer paso de esa rutina pasa del baseline actual (~0% según feedback inicial de uso) a al menos 50%.
- **SC-002**: Los usuarios que apagan el cue con QR válido lo hacen en menos de 30 segundos desde que la cámara queda abierta en el 80% de las ocasiones (mide que el flujo de escaneo en sí no es frustrante). *Verificación: cualitativa por el usuario único de la app — sin métricas automatizadas en esta feature. Si en uso real el escaneo se percibe lento, se ajusta en feature posterior.*
- **SC-003**: El uso del botón de emergencia "No puedo escanear" representa menos del 10% de los apagados totales tras la primera semana de uso (mide que el escape razonable no degrada el incentivo). *Verificación: el flag `emergency_dismiss` se persiste en la tabla `routine_executions`, lo cual permite consulta manual vía adb/sqlite. UI de stats/historial es scope de feature posterior, NO entra aquí.*
- **SC-004**: La activación inicial del toggle + registro del QR se completa en menos de 90 segundos para un usuario que ya tiene el QR físicamente disponible.
- **SC-005**: Cero regresiones en rutinas sin QR: el flujo actual (botón "Ya lo hice") sigue funcionando idéntico para rutinas con el toggle desactivado.
- **SC-006**: El usuario reporta subjetivamente que "ya no puedo apagar la alarma medio dormido en automático" — verificable mediante el propio feedback continuo del usuario único de la app.

## Assumptions

- **Asunción 1 — Usuario único**: la app es de uso personal del autor. No hay multiusuario, no hay sincronización entre dispositivos, no hay backup en la nube. La validación de QR ocurre 100% offline.
- **Asunción 2 — QR físico estable**: el usuario es responsable de mantener el QR físico legible, pegado, no deteriorado. La app no soluciona el caso de QR borroso por mala impresión.
- **Asunción 3 — Cámara trasera principal**: el escáner usa la cámara trasera del dispositivo. No se contempla cámara frontal ni selección entre cámaras.
- **Asunción 4 — Tipo de código**: solo se soporta QR Code estándar. No se soportan barras 1D, Data Matrix, Aztec, etc. (puede ampliarse en feature futura si fuera útil).
- **Asunción 5 — Validación exacta**: la coincidencia es byte-for-byte sobre el contenido textual decodificado. No hay normalización de espacios, capitalización ni encoding. Si el usuario registra un QR con espacios accidentales al final, ese mismo QR debe escanearse después.
- **Asunción 6 — Posponer sigue sin QR (decisión revisable)**: el primer release deja los botones de posponer sin requerir QR. Si en uso real se detecta que "posponer" se convierte en el nuevo escape fácil (el usuario lo usa 3 veces seguidas y vuelve a dormir), una feature posterior puede endurecer también el posponer. No es necesario decidirlo hoy.
- **Asunción 7 — Botón de emergencia tras 60s**: confirmado en clarificación. El umbral de 60 segundos sigue el patrón anti-snooze estándar (suficiente para romper el sueño profundo y salir de la cama). Si en uso real se detecta abuso, se ajusta en una feature posterior.
- **Asunción 8 — No se toca "acostarse temprano"**: el problema de adherencia para rutinas vespertinas/nocturnas que compiten contra dopamina activa (no contra el sueño) es estructuralmente distinto y requiere otro tratamiento. Fuera de alcance aquí.
- **Asunción 9 — Permiso de cámara como `CRITICAL_VERIFIABLE`**: el permiso de cámara es estándar Android (`android.permission.CAMERA`) verificable por la API pública del sistema. Se cablea en `HyperOsPermissionsState` o módulo análogo si la feature lo requiere, pero NO es necesario para ejecutar rutinas sin QR (solo bloquea las que sí lo usan).
