# Feature Specification: Alarm Ring Spike

**Feature Branch**: `001-alarm-ring-spike`

**Created**: 2026-05-25

**Status**: Draft

**Input**: Spike de validación que prueba el camino crítico de la alarma de Cue — disparar manualmente desde un botón, encender pantalla, aparecer sobre lock screen, sonar bypaseando silencio, vibrar, y poder apagarse con un botón. Sin scheduling (a hora futura), sin persistencia, sin CRUD. Su única misión es validar que la cadena técnica Receiver → ForegroundService → Activity full-screen funciona en POCO F5 con HyperOS antes de invertir en features de producto.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Disparar y apagar alarma de prueba (Priority: P1)

Como usuario con todos los permisos críticos concedidos, presiono un botón en la pantalla principal de Cue para disparar una alarma de prueba inmediatamente. La alarma aparece a pantalla completa, suena, vibra, y se detiene cuando presiono "Aceptar". Repito la prueba en distintos escenarios del teléfono (pantalla apagada, otra app abierta, lock screen) para verificar que el comportamiento es consistente.

**Why this priority**: Es el corazón del spike. Sin esto el proyecto Cue no puede avanzar — toda decisión de scheduling, persistencia o UI de configuración asume que la alarma se ve y se oye al disparar. Validarlo aislado evita invertir en lo demás antes de saber que la base funciona en HyperOS.

**Independent Test**: Con la app instalada en POCO F5 y los toggles HyperOS concedidos, presionar el botón y observar el comportamiento físico del teléfono en cada uno de los 5 escenarios. No requiere ninguna otra feature de Cue para probarse.

**Acceptance Scenarios**:

1. **Given** la app está abierta en foreground y el usuario está mirando la pantalla, **When** presiona "Disparar alarma de prueba", **Then** la pantalla de alarma reemplaza la pantalla actual con tono sonando, vibración activa, hora actual visible, label "Alarma de prueba" visible y botón "Aceptar" visible.
2. **Given** la app fue abierta hace minutos y el usuario ahora está en otra app, **When** presiona "Disparar alarma de prueba" (por instrumentación de prueba — no aplica visualmente porque está en otra app), **Then** la pantalla de alarma aparece sobre la otra app sin que el usuario tenga que volver a Cue.
3. **Given** la pantalla del teléfono está apagada, **When** se dispara la alarma de prueba, **Then** la pantalla se enciende automáticamente mostrando la pantalla de alarma.
4. **Given** el teléfono está bloqueado mostrando lock screen, **When** se dispara la alarma, **Then** la pantalla de alarma aparece encima del lock screen, no detrás de él.
5. **Given** la alarma está sonando y vibrando, **When** el usuario presiona "Aceptar", **Then** el sonido se detiene, la vibración se detiene, la pantalla de alarma se cierra y el teléfono vuelve al estado anterior (lock screen, otra app, o pantalla apagada según corresponda).
6. **Given** el teléfono está en modo silencio (no DND), **When** se dispara la alarma, **Then** el tono se reproduce a volumen audible.
7. **Given** el teléfono está en modo Do Not Disturb con bloqueo total de alarmas, **When** se dispara la alarma, **Then** el sistema respeta DND y la alarma no produce sonido (la pantalla y vibración pueden seguir activas).

---

### User Story 2 - Onboarding de permisos HyperOS (Priority: P2)

Como usuario que abre la app por primera vez (o que la abre después de haber revocado un permiso), Cue me muestra una pantalla de onboarding que lista los permisos críticos no concedidos. Por cada permiso, hay un botón que abre los Ajustes correspondientes para concederlo, o instrucciones con la ruta exacta en Ajustes si no hay deep link. La app re-verifica cuando vuelvo de Ajustes. No me deja disparar la alarma de prueba hasta que todos los permisos críticos están concedidos.

**Why this priority**: HyperOS no concede automáticamente los toggles que necesita Cue (autostart, ventanas emergentes en background, mostrar en lock screen). Sin esta guía, presionar "Disparar alarma de prueba" simplemente no haría nada visible — la alarma fallaría silenciosamente y el usuario no sabría por qué. P2 porque la US1 es la validación esencial; el onboarding habilita la US1 pero no es el "punto" de Cue.

**Independent Test**: Instalar la app en un POCO F5 sin ningún toggle HyperOS concedido. Abrir la app y verificar que aparece el onboarding listando los permisos faltantes. Conceder cada uno y verificar que el onboarding se cierra o quita el item correspondiente, permitiendo eventualmente acceder al botón de disparo.

**Acceptance Scenarios**:

1. **Given** la app se abre por primera vez en un POCO F5 con todos los toggles HyperOS sin conceder, **When** carga la pantalla principal, **Then** se muestra el onboarding listando al menos: autostart, sin restricciones de batería, mostrar en pantalla de bloqueo, ventanas emergentes en background, notificaciones de pantalla completa.
2. **Given** el onboarding está mostrando un permiso con deep link disponible, **When** el usuario presiona "Conceder" en ese item, **Then** se abre el panel de Ajustes correspondiente al permiso.
3. **Given** el onboarding está mostrando un permiso sin deep link (autostart, ventanas emergentes), **When** el usuario presiona "Cómo concederlo" o equivalente, **Then** se muestra una instrucción textual con la ruta en Ajustes y un botón que abre los Ajustes generales de la app como fallback.
4. **Given** el usuario concedió un permiso desde Ajustes y vuelve a Cue, **When** la pantalla principal recibe foco, **Then** el onboarding re-verifica los permisos y oculta los items ya concedidos.
5. **Given** el usuario concedió todos los permisos críticos, **When** la pantalla principal carga, **Then** el onboarding desaparece y el botón "Disparar alarma de prueba" queda accesible.
6. **Given** el usuario ya había concedido todos los permisos pero revocó uno mientras usaba otra app, **When** vuelve a Cue, **Then** el onboarding re-aparece para ese permiso específico.

---

### Edge Cases

- ¿Qué pasa si el usuario llega a la pantalla de alarma de prueba pero el teléfono se queda sin batería antes de presionar "Aceptar"? El proceso normal de apagado del sistema cierra todo; no hay estado a preservar porque el spike no persiste nada.
- ¿Qué pasa si llega una llamada entrante mientras la alarma suena? Fuera de scope del spike — no probamos integración con tele/llamada en esta iteración. El comportamiento queda en manos del sistema operativo.
- ¿Qué pasa si el usuario presiona "Disparar alarma" dos veces seguidas rápidamente? El sistema MUST descartar el segundo disparo (la alarma ya está activa). No debe duplicar el sonido ni lanzar una segunda Activity.
- ¿Qué pasa si la alarma está sonando y el usuario apaga manualmente el teléfono (botón de power largo)? El proceso normal de apagado detiene todo. No hay estado a preservar.
- ¿Qué pasa si el usuario revoca un toggle HyperOS mientras la alarma está activa? El comportamiento depende del toggle específico y del momento; no es responsabilidad del spike garantizar nada en este caso. Si pasa, el usuario simplemente cierra la app y vuelve al onboarding.
- ¿Qué pasa si el sistema operativo decide matar el proceso de Cue justo cuando se va a disparar la alarma? El spike NO compromete fiabilidad para alarmas no disparadas todavía — esa es responsabilidad de scheduling (feature 2). Si la app está viva y el botón se presionó, el flujo debe completarse.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: La pantalla principal de Cue MUST mostrar un botón "Disparar alarma de prueba" cuando todos los permisos críticos están concedidos.
- **FR-002**: La pantalla principal MUST mostrar el onboarding de permisos cuando al menos un permiso crítico no está concedido, ocultando el botón de disparo en ese estado.
- **FR-003**: El onboarding MUST listar al menos cinco permisos críticos para HyperOS: autostart, exención de optimización de batería, mostrar en pantalla de bloqueo, ventanas emergentes en background, notificaciones de pantalla completa.
- **FR-004**: Por cada permiso del onboarding, el sistema MUST proveer un mecanismo para abrir los Ajustes relevantes: deep link directo cuando exista, o botón a Ajustes generales de la app con instrucciones textuales como fallback.
- **FR-005**: El sistema MUST re-verificar el estado de todos los permisos cada vez que la pantalla principal vuelve a primer plano.
- **FR-006**: Al presionar "Disparar alarma de prueba", el sistema MUST iniciar el flujo de alarma aunque la pantalla esté apagada, la app esté en background o el teléfono esté bloqueado.
- **FR-007**: Cuando la alarma se dispara con la pantalla apagada, el sistema MUST encenderla automáticamente sin que el usuario tenga que tocarla.
- **FR-008**: Cuando la alarma se dispara con el teléfono bloqueado, la pantalla de alarma MUST aparecer encima del lock screen, no detrás ni como notificación pasiva.
- **FR-009**: Cuando la alarma se dispara con otra app en foreground, la pantalla de alarma MUST aparecer sobre esa app, capturando el foco visual.
- **FR-010**: La alarma MUST reproducir el tono de alarma por defecto del sistema en bucle continuo mientras está activa.
- **FR-011**: El sonido de la alarma MUST bypasear el modo silencio del teléfono (modo silencio "normal", no DND).
- **FR-012**: El sonido de la alarma MUST respetar la configuración Do Not Disturb cuando el usuario la haya configurado para bloquear alarmas.
- **FR-013**: La alarma MUST vibrar el teléfono con un patrón continuo (períodos alternados de vibración y pausa) mientras esté sonando.
- **FR-014**: La pantalla de alarma MUST mostrar visiblemente al menos: hora actual del sistema, el label estático "Alarma de prueba", y un botón claramente etiquetado "Aceptar".
- **FR-015**: Al presionar "Aceptar", el sistema MUST detener el sonido en menos de 500 ms, detener la vibración, cerrar la pantalla de alarma, y restaurar el estado del teléfono inmediatamente anterior al disparo (lock screen, app previa, o pantalla apagada).
- **FR-016**: Mientras una alarma de prueba esté activa, presionar nuevamente "Disparar alarma de prueba" desde cualquier acceso MUST descartarse silenciosamente sin duplicar el sonido ni lanzar una segunda pantalla de alarma.
- **FR-017**: Mientras la pantalla de alarma esté visible, presionar el botón "atrás" del sistema MUST NO cerrarla. La única vía de salida válida es el botón "Aceptar" del DismissComposable. (Comportamiento "no-escape" — ver ADR-011.)
- **FR-018**: Si el usuario manda la pantalla de alarma a background (gesto home, recents, otra app, lock manual, etc.) mientras la alarma sigue activa, el sistema MUST traerla de vuelta al primer plano automáticamente. Único modo de salir: tap "Aceptar".
- **FR-019**: Para facilitar pruebas del escenario "pantalla apagada / lock screen" sin herramientas externas, el botón de disparo MUST iniciar la alarma tras un countdown breve (por defecto 5 segundos) durante el cual el usuario puede cancelar o bloquear la pantalla. La cancelación retorna al estado anterior sin disparar la alarma. Esta es funcionalidad de spike — la feature de scheduling real (a una hora futura) no usa este mecanismo.

### Key Entities

No aplica para este spike — no hay entidades persistentes ni serializables. El único estado runtime es:

- **AlarmaActiva**: estado en memoria (booleano) que indica si una alarma de prueba está actualmente sonando. Existe solo durante el ciclo de vida del proceso y se descarta al cerrar la app o al presionar "Aceptar".

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: En un POCO F5 con HyperOS y los cinco permisos críticos concedidos, presionar "Disparar alarma de prueba" produce el comportamiento esperado (encender pantalla si aplica, mostrarse encima de cualquier capa visual, sonar, vibrar) con éxito en al menos 5 de 5 intentos manuales por cada uno de los 5 escenarios definidos (foreground, background reciente, pantalla apagada, otra app abierta, lock screen) — total mínimo 25 ejecuciones exitosas de 25 intentos.
- **SC-002**: Cuando un permiso crítico está sin conceder, el onboarding lo identifica como faltante en el 100% de las aperturas de la app (verificable revocando manualmente cada permiso uno a uno y abriendo la app).
- **SC-003**: Al presionar "Aceptar" durante una alarma activa, el sonido se detiene en menos de 500 ms percibidos por el usuario y la pantalla de alarma desaparece sin dejar artefactos visuales (fantasmas, freeze, retorno tardío al estado previo).
- **SC-004**: Un usuario sin conocimiento previo de HyperOS puede completar el onboarding inicial (conceder los cinco toggles) en menos de 5 minutos usando solamente las instrucciones e indicaciones de la app, sin consultar documentación externa.
- **SC-005**: Presionar dos veces seguidas el botón de disparo dentro de un segundo produce una sola alarma sonando, nunca dos solapadas (verificable auditivamente — un solo loop de tono, no eco).

## Assumptions

- El dispositivo de prueba primario es un POCO F5 con HyperOS, considerado el caso peor para background work en Android. El comportamiento en otros OEMs queda fuera del scope explícito del spike pero se asume que funcionará igual o mejor.
- `minSdk` quedó en API 34 (Android 14) tras el bump documentado en ADR-013. La app no soporta Android 12/13 — esa compatibilidad fue descartada por uso de APIs nativas de Android 14 que no tienen fallback razonable.
- El usuario instala la app desde el APK debug generado por el proyecto, no desde Play Store. La verificación de permisos no depende de auto-grants de Play Store.
- El tono de alarma usado es el "por defecto del sistema" (`RingtoneManager.getDefaultUri(TYPE_ALARM)`); la selección de tono custom queda fuera del spike.
- La verificación de los criterios de éxito es manual — el spike no contempla tests automatizados para el comportamiento sobre lock screen ni para audio (no son testeables fielmente con instrumentación).
- El usuario interactúa físicamente con el dispositivo durante las pruebas y puede observar comportamiento visual y auditivo.
- HyperOS no introduce nuevas restricciones después de mayo 2026 que rompan FGS `systemExempted` o `showWhenLocked` antes de completar el spike.
- La feature de scheduling (programar a una hora futura) y persistencia (Room) se construirán en features posteriores y NO son dependencia para que este spike valide su criterio de éxito.
- El onboarding identifica al menos los cinco permisos HyperOS críticos enumerados, pero podría incluir permisos Android estándar adicionales (POST_NOTIFICATIONS, etc.) si la verificación runtime lo amerita.
