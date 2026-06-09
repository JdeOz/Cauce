# Feature Specification: Rutinas guiadas multi-paso (MVP Cauce)

**Feature Branch**: `002-rutinas-guiadas`

**Created**: 2026-06-09

**Status**: Draft

**Input**: User description: "Feature 002 de Cauce. Rutinas multi-paso guiadas que disparan a hora fija y llevan al usuario paso a paso. La app actúa como función ejecutiva externa para una persona con sospecha de TDAH adulto: muestra siempre qué toca hacer ahora, guía por rutinas paso a paso con tiempo visible, y estructura el día sin saturar. Sin gamificación, sin streaks, sin culpa, sin configuración compleja. Cinco rutinas hardcoded en el MVP (matutina, mediodía, caminata, cena, nocturna). Seis pantallas: Ahora, Rutina en ejecución, Lista de rutinas, Detalle de rutina, Vista del día completo, Onboarding."

## Clarifications

### Session 2026-06-09

- Q: Ventana de tolerancia desde la hora de disparo si el dispositivo estaba apagado o reiniciándose → A: 15 min (equivalente al comportamiento default de alarmas del sistema Android)
- Q: Cuando una rutina se pierde por superposición (la anterior siguió abierta >30 min), ¿se notifica al usuario? → A: Notificación silenciosa (sin sonido ni vibración) con texto neutro, tap → abre "Ahora"
- Q: Alcance del onboarding de Permisos (sub-pantalla 6.2) → A: Permisos runtime + deep-link al checklist HyperOS dentro de la misma pantalla. Primero diálogos nativos de runtime; después aparece sección "Configurar HyperOS" con botón "Abrir checklist HyperOS" que lleva al flujo de feature 001. "Después" sigue siendo opción de skip total.
- Q: ¿El timer del paso corre en wall-time real o se pausa cuando la app pierde el foreground? → A: Wall-time real. El timer cuenta tiempo del reloj independientemente de si la app está en foreground; la mayoría de pasos (paseo, ducha, cocinar) se ejecutan con la app en background y el "tiempo restante" tiene sentido solo si es real.
- Q: ¿Qué hace el botón "back" del dispositivo durante la pantalla full-screen de Rutina en ejecución? → A: Minimiza la rutina a background (no abandona). La rutina sigue activa con su notif persistente; volver al primer plano se hace tocando la notif. En esta versión MVP no hay botón "cerrar rutina" explícito — para abandonar realmente, el usuario completa/salta todos los pasos o deja correr el timeout de 2 horas.

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Disparo y guía paso a paso de una rutina (Priority: P1)

A la hora exacta de una rutina activada, la app toma el control de la pantalla del dispositivo (incluso si está bloqueado o el usuario está en otra app), suena y vibra como una alarma, y muestra el primer paso. El usuario avanza paso a paso usando "Ya lo hice" hasta completar la rutina. Cada paso tiene un timer visual que indica cuánto tiempo se estima para ese paso, pero el paso solo avanza cuando el usuario lo confirma — el timer es referencia, no obligación.

**Why this priority**: Es el corazón del producto. Sin esto, la app no entrega ningún valor; con solo esto y la rutina matutina hardcoded ON, el usuario ya tiene un MVP funcional que le estructura las mañanas. Cualquier otra pantalla es accesoria a esta capacidad.

**Independent Test**: Con permisos otorgados manualmente, configurar la rutina matutina para que dispare en pocos minutos. Bloquear el dispositivo y esperar. Verificar: (1) la rutina dispara aunque el dispositivo esté bloqueado, (2) suena y vibra, (3) el primer paso aparece a pantalla completa, (4) "Ya lo hice" avanza correctamente a través de los 12 pasos, (5) al completar el último paso aparece la pantalla de cierre y vuelve a "Ahora".

**Acceptance Scenarios**:

1. **Given** la rutina matutina está activada y son las 07:59, **When** llegan las 08:00, **Then** la app toma pantalla completa, suena y vibra, y muestra el paso 1 ("Levantarme") con su timer visual de 1 minuto.
2. **Given** el dispositivo está bloqueado en pantalla de bloqueo, **When** dispara una rutina, **Then** la rutina toma la pantalla por encima del bloqueo sin requerir desbloqueo previo.
3. **Given** el usuario está viendo el paso 5 de una rutina, **When** toca "Ya lo hice", **Then** la app marca el paso 5 como completado y muestra el paso 6.
4. **Given** el timer del paso muestra 00:30, **When** transcurren 60 segundos, **Then** el timer queda fijo en 00:00 con un cambio visual sutil (sin sonido) y el paso permanece esperando confirmación del usuario.
5. **Given** el usuario está en el último paso, **When** toca "Ya lo hice", **Then** aparece la pantalla "Rutina completada" con resumen breve y botón "Cerrar". Tras 10 segundos o tap "Cerrar", la app vuelve a "Ahora".
6. **Given** el usuario quiere demorar un paso, **When** toca "Posponer paso" y elige "+5 min", **Then** la rutina se pausa, se silencia, y a los 5 minutos aparece una notificación normal para retomar desde ese paso. Al tocarla, la rutina vuelve a pantalla completa en el mismo paso.
7. **Given** el usuario quiere omitir un paso, **When** toca "Saltar paso", **Then** la app marca el paso como omitido y avanza al siguiente inmediatamente, sin pedir confirmación ni mostrar mensaje de reproche.
8. **Given** un paso está marcado como opcional (como "Audiolibro" en la nocturna), **When** el usuario lo salta, **Then** el paso se marca como "no aplicable" en lugar de "omitido", y la UI lo distingue visualmente del salto manual de un paso obligatorio.

---

### User Story 2 — Pantalla "Ahora" como respuesta inmediata a "¿qué hago?" (Priority: P2)

La pantalla principal de la app responde en menos de 2 segundos a la pregunta "¿qué toca ahora?". Tiene tres estados según el momento del día: hay una rutina activa, hay tiempo libre con rutinas próximas, o el día ya está completo y la próxima rutina es mañana.

**Why this priority**: Es la entrada del usuario a la app cuando la abre sin disparo automático. Aporta visibilidad permanente del estado, principio central de la filosofía TDAH. Independiente porque puede existir aunque no haya pantallas auxiliares (Lista, Detalle, Día).

**Independent Test**: Abrir la app en tres momentos distintos: (1) durante una rutina activa, (2) en un hueco entre rutinas, (3) después de la última rutina del día. Verificar que en cada caso la pantalla "Ahora" comunica claramente el estado y la próxima acción esperada sin que el usuario tenga que navegar a otra pantalla.

**Acceptance Scenarios**:

1. **Given** hay una rutina activa con el usuario en el paso 6 de 12, **When** el usuario abre la app, **Then** la pantalla "Ahora" muestra el paso 6 con su timer visual, los botones "Ya lo hice / Posponer / Saltar paso", el indicador "Paso 6 de 12" y el nombre de la rutina.
2. **Given** son las 10:30 y la próxima rutina activada es Mediodía a las 13:00, **When** el usuario abre la app, **Then** la pantalla muestra "Tiempo libre" sin mensajes de culpa ni sugerencias, junto con la lista de las próximas 1-3 rutinas del día con sus horas.
3. **Given** ya pasó la última rutina activada del día (por completarse o por abandono), **When** el usuario abre la app, **Then** la pantalla muestra "Día completo. Próxima: [primera rutina activada de mañana] a las [hora]".
4. **Given** el usuario está en la pantalla "Ahora" en estado "Tiempo libre", **When** toca el botón contextual "Ver todas las rutinas", **Then** navega a la Lista de rutinas.
5. **Given** el usuario está en la pantalla "Ahora", **When** toca el botón contextual "Ver día completo", **Then** navega a la Vista del día completo.

---

### User Story 3 — Activación gradual de rutinas adicionales (Priority: P3)

Al instalar la app, solo la rutina matutina está activada. El usuario puede activar las otras 4 cuando se sienta listo (no todas a la vez, según su propio ritmo de adopción). La lista de rutinas le permite ver las 5 rutinas en orden cronológico del día con un switch on/off por rutina.

**Why this priority**: Habilita la app más allá del primer hábito. Sin esto, el usuario solo puede usar la rutina matutina por siempre. Permite la flexibilidad clave del producto (adopción gradual) sin abrir la puerta a la complejidad de edición (que está fuera de scope).

**Independent Test**: Verificar que al instalar, solo la matutina está ON. Activar la rutina mediodía desde la Lista. Verificar que mediodía dispara a las 13:00. Desactivarla. Verificar que ya no dispara.

**Acceptance Scenarios**:

1. **Given** la app está recién instalada, **When** el usuario navega a la Lista de rutinas, **Then** ve las 5 rutinas en orden cronológico (08:00, 13:00, 17:30, 21:00, 23:30) con el switch de "Matutina" en ON y los otros 4 en OFF.
2. **Given** la rutina "Mediodía" está OFF, **When** el usuario toca su switch para activarla, **Then** el switch pasa a ON, el cambio persiste tras cerrar y reabrir la app, y a las 13:00 (o la próxima ocurrencia futura) la rutina dispara.
3. **Given** la rutina "Caminata" está ON, **When** el usuario la desactiva tocando su switch, **Then** la rutina ya no aparece en pre-avisos ni en la Vista del día completo, y no dispara a las 17:30.
4. **Given** el usuario está en la Lista de rutinas, **When** toca cualquier card de rutina (sin tocar el switch), **Then** navega al Detalle de esa rutina.

---

### User Story 4 — Onboarding la primera vez (Priority: P4)

La primera vez que el usuario abre la app después de instalarla, ve 3 pantallas secuenciales: bienvenida con el concepto de la app, solicitud de permisos críticos, y recomendación de empezar gradualmente. Después nunca más vuelve a aparecer.

**Why this priority**: Necesario para que las alarmas funcionen (los permisos son condición técnica), pero como los permisos pueden otorgarse manualmente desde Settings del sistema operativo, no es bloqueante para el flujo P1 al testear. En la realidad de uso final sí es necesario.

**Independent Test**: Instalar la app por primera vez. Verificar que aparece la Bienvenida, después la pantalla de Permisos, después la pantalla de "Empezar con poco", y al finalizar lleva a "Ahora". Cerrar y reabrir la app — verificar que ya NO aparece el onboarding, va directo a "Ahora".

**Acceptance Scenarios**:

1. **Given** la app está recién instalada y nunca se ha abierto, **When** el usuario la abre por primera vez, **Then** ve la pantalla de Bienvenida con el nombre "Cauce" y una explicación corta del concepto de rutinas guiadas + botón "Continuar".
2. **Given** el usuario está en la pantalla de Bienvenida, **When** toca "Continuar", **Then** ve la pantalla de Permisos con explicación corta del por qué y botones "Otorgar permisos" / "Después".
3. **Given** el usuario está en la pantalla de Permisos, **When** toca "Otorgar permisos", **Then** el sistema operativo presenta los diálogos nativos de runtime (notificaciones, alarmas exactas) en secuencia; al completarlos aparece dentro de la misma pantalla la sección "Configurar HyperOS" con un botón que abre el checklist HyperOS heredado de feature 001. El usuario puede completar el checklist HyperOS o saltarlo (botón "Continuar" sigue disponible).
4. **Given** el usuario está en la pantalla de Permisos, **When** toca "Después", **Then** la pantalla se salta entera (sin pedir runtime ni mostrar HyperOS) y avanza directamente al paso 6.3.
5. **Given** el usuario completó las pantallas anteriores, **When** ve la tercera pantalla, **Then** lee la recomendación de empezar con solo la rutina matutina activada (las demás están OFF) y toca "Entendido, empezar" para llegar a "Ahora".
6. **Given** el usuario ya completó el onboarding una vez, **When** cierra y reabre la app, **Then** abre directamente en "Ahora" y NO vuelve a ver el onboarding, ni desde "Acerca de" ni desde ningún otro flujo.

---

### User Story 5 — Vista del día completo con timeline vertical (Priority: P5)

El usuario puede ver una línea de tiempo vertical del día con las rutinas activadas marcadas en sus horas, con una marca visual destacada de "ahora mismo".

**Why this priority**: Aporta contexto temporal y permite anticipación, pero no es esencial para usar la app día a día. Las rutinas disparan automáticamente — la timeline es un panorama, no la entrada al uso.

**Independent Test**: Con varias rutinas activadas, abrir Vista del día completo. Verificar que solo aparecen las rutinas activadas, en orden cronológico, con la marca de "ahora" en la posición temporal correcta. Tocar una rutina y verificar que navega al Detalle de esa rutina.

**Acceptance Scenarios**:

1. **Given** las rutinas Matutina y Cena están activadas, las demás OFF, **When** el usuario abre Vista del día completo, **Then** ve solo dos bloques en la timeline (Matutina a las 08:00 y Cena a las 21:00); las rutinas desactivadas no aparecen.
2. **Given** son las 14:00, **When** el usuario abre Vista del día completo, **Then** ve una marca visual destacada en la posición de las 14:00 ("ahora mismo").
3. **Given** una rutina dura 2h 30min (Caminata), **When** se ve en la timeline, **Then** su bloque visual es proporcionalmente más grande que el de una rutina de 30min (Mediodía).
4. **Given** el usuario está en Vista del día completo, **When** toca el bloque de una rutina, **Then** navega al Detalle de esa rutina.

---

### User Story 6 — Detalle de rutina como vista informativa (Priority: P6)

El usuario puede ver todos los pasos de una rutina específica, con su orden, título, duración estimada y placeholder de imagen demostrativa si aplica. La vista es solo informativa: no permite editar nada.

**Why this priority**: Útil pero no esencial. Permite al usuario revisar qué hay en una rutina sin esperar a que dispare. Edición está fuera de scope, así que esta pantalla es puramente de lectura.

**Independent Test**: Navegar al Detalle de la rutina matutina. Verificar que ve los 12 pasos en orden, cada uno con su duración. Verificar que no hay ningún control de edición.

**Acceptance Scenarios**:

1. **Given** el usuario tocó la rutina "Caminata" en la Lista o la Vista del día, **When** llega al Detalle, **Then** ve el nombre "Caminata" arriba con botón regreso, los datos generales (hora 17:30, duración total ~2h 30min, # pasos), y la lista vertical de step cards.
2. **Given** un paso tiene placeholder de imagen demostrativa (ej. mini-estiramientos), **When** se ve en el Detalle, **Then** aparece el placeholder junto al título y la duración del paso.
3. **Given** el usuario está en el Detalle, **When** toca el botón de regreso, **Then** vuelve a la pantalla anterior (Lista o Vista del día, según de dónde haya venido).

---

### Edge Cases

- **Reboot durante o cerca de la hora de disparo**: si el dispositivo arranca después de la hora de disparo de una rutina, la rutina dispara igual con su retraso siempre que el retraso sea **≤ 15 min**. Si pasaron más de 15 min desde la hora original, la rutina se considera perdida ese día y se reprograma para el día siguiente. Por ejemplo: matutina dispara 08:00. Si el dispositivo prende 08:14, la matutina dispara inmediatamente. Si prende 08:30, ya no dispara ese día.
- **Rutina activa al rebootear**: si una rutina estaba en curso cuando se reinició el dispositivo y han pasado menos de 2h desde su disparo original, se reanuda en el paso donde quedó. Si pasaron más de 2h, se marca abandonada y no se reanuda.
- **Superposición de rutinas**: si una rutina sigue activa cuando dispara la siguiente, la nueva NO toma pantalla — espera con una notificación que dice "[Nueva rutina] esperando — termina o cierra la actual". Al cerrar la actual, la nueva entra.
- **Rutina perdida por superposición prolongada**: si pasan más de 30 min sin que el usuario cierre la rutina anterior, la rutina nueva se considera perdida y se reprograma para mañana. La app emite una **notificación silenciosa** (sin sonido ni vibración) con texto neutro del estilo "[Caminata] no entró hoy. Mañana vuelve a su hora." Tap → abre "Ahora".
- **Timeout de rutina sin completarse**: si pasan más de 2 horas desde el disparo sin que el usuario complete o cierre la rutina, se marca abandonada automáticamente y se cierra.
- **Usuario sale de la app durante una rutina activa**: la rutina sigue activa internamente. Una notificación persistente muestra paso actual + tiempo restante. Tocar la notificación devuelve al usuario al paso exacto donde estaba. El timer corre en wall-time real (FR-019a) — no se pausa por background.
- **Botón "back" durante una rutina activa**: minimiza la rutina a background (no la cierra ni abandona). La rutina sigue activa, accesible vía notif persistente. No hay botón "cerrar rutina" explícito en MVP; para abandonar realmente, completar/saltar todos los pasos o esperar el timeout de 2h.
- **Pantalla bloqueada cuando dispara una rutina**: la rutina aparece sobre el bloqueo sin requerir desbloqueo previo (igual que una alarma del sistema).
- **Permisos críticos denegados**: si el usuario rechaza permisos en el onboarding o los revoca después, las rutinas no podrán disparar a pantalla completa. La app debe seguir abriendo pero comunicar el estado (sin culpabilizar). [El alcance exacto de esto se trata en plan técnico — no en esta spec.]
- **Cambio de hora del sistema** (cambio manual, zona horaria, horario de verano): las rutinas reprogramadas siguen vigentes con la nueva hora del sistema. No se intenta detectar ni alertar.
- **Modo "no molestar" del sistema activado**: las rutinas siguen disparando con sonido y vibración (son alarmas, no notificaciones convencionales).
- **Dispositivo en silencio**: las rutinas siguen disparando con vibración y pantalla completa. El sonido respeta el modo silencio del usuario.
- **Llamada entrante cuando dispara una rutina**: el comportamiento se hereda de feature 001 (la llamada toma prioridad, la rutina queda en espera y aparece cuando la llamada termina).
- **Toque de "Cerrar" en la pantalla de "Rutina completada" antes de los 10s**: cierra inmediatamente y vuelve a "Ahora", sin esperar el timer.
- **Caminata paso "Volver a casa"**: se asume que se fusiona con el paso anterior ("Salir a caminar"), de modo que Caminata tiene 11 pasos efectivos en lugar de 12 (ver Assumptions).
- **Alcance del onboarding de Permisos**: la sub-pantalla 6.2 cubre dos secciones secuenciales dentro de la misma pantalla. (1) Permisos runtime estándar (notificaciones, alarmas exactas), solicitados por diálogos nativos del sistema. (2) Sección "Configurar HyperOS" con botón "Abrir checklist HyperOS" que deep-linkea al flujo de configuración HyperOS que ya existe desde feature 001. El botón "Después" del onboarding skipea toda la pantalla y avanza al paso 6.3.

## Requirements *(mandatory)*

### Functional Requirements

#### Sobre las rutinas y los pasos

- **FR-001**: La app debe incluir 5 rutinas preconfiguradas (Matutina, Mediodía, Caminata, Cena, Nocturna), cada una con su nombre, hora de disparo, conjunto ordenado de pasos y duración estimada por paso. Las rutinas no son editables por el usuario.
- **FR-002**: Cada paso debe tener: orden dentro de la rutina, título, duración estimada en minutos, y opcionalmente un indicador de "opcional" o de "imagen demostrativa aplica".
- **FR-003**: Cada rutina debe tener un estado de activación on/off persistente entre sesiones.
- **FR-004**: La rutina Matutina debe estar activada por defecto al instalar la app; las otras 4 deben estar desactivadas por defecto.
- **FR-005**: El usuario debe poder cambiar el estado on/off de cualquier rutina desde la Lista de rutinas.

#### Sobre el disparo automático

- **FR-006**: Cada rutina activada debe disparar automáticamente a su hora exacta de inicio, tomando control de la pantalla del dispositivo a pantalla completa.
- **FR-007**: El disparo debe ocurrir incluso si el dispositivo está bloqueado, en otra app, o en estado de bajo consumo.
- **FR-008**: Al disparar, la app debe reproducir sonido y vibración equivalentes a una alarma del sistema.
- **FR-009**: Todas las rutinas excepto la Matutina deben emitir un pre-aviso 10 minutos antes de su hora de disparo, como notificación normal (sin pantalla completa, sin sonido fuerte), con el texto "En 10 min empieza [nombre de la rutina]". Tocar la notificación abre la app en "Ahora".

#### Sobre la ejecución de una rutina

- **FR-010**: Al disparar, debe aparecer inmediatamente el primer paso de la rutina en pantalla completa.
- **FR-011**: Cada paso debe mostrar: nombre de la rutina, indicador "Paso X de Y", título del paso, duración estimada, timer visual contando hacia abajo desde la duración estimada, y placeholder de imagen demostrativa si el paso aplica.
- **FR-012**: El usuario debe poder marcar el paso actual como completado con un botón principal "Ya lo hice"; al hacerlo, la app avanza al siguiente paso.
- **FR-013**: El usuario debe poder posponer el paso actual con un botón secundario "Posponer paso" que ofrece dos opciones: +5 min o +10 min. Al elegir, la rutina se pausa y se silencia; al cumplirse el tiempo, emite una notificación normal para retomar desde ese paso.
- **FR-014**: El usuario debe poder saltar el paso actual con un botón secundario "Saltar paso"; al hacerlo, la app marca el paso como omitido y avanza al siguiente sin pedir confirmación.
- **FR-015**: El timer visual del paso debe contar hacia abajo desde la duración estimada del paso. Al llegar a cero, debe quedar fijo en 00:00 con un cambio visual sutil (color o pulso). No debe emitir sonido al llegar a cero. No debe pasar a contar negativos. No debe forzar el avance del paso.
- **FR-016**: El paso opcional, al ser saltado por el usuario, debe registrarse internamente como "no aplicable" (no como "omitido"), y debe distinguirse visualmente en la UI durante la ejecución de la rutina.
- **FR-017**: Al completar el último paso de la rutina, la app debe mostrar una pantalla breve de "Rutina completada" con un texto corto sin efusividad, un resumen mínimo (pasos completados, pasos saltados, duración real vs estimada) y un botón "Cerrar". Esta pantalla debe cerrarse automáticamente tras 10 segundos o cuando el usuario toque "Cerrar", lo que ocurra primero. Tras cerrarse, la app debe navegar a "Ahora".

#### Sobre la persistencia y la reanudación

- **FR-018**: El estado de una rutina activa (paso actual, pasos completados, pasos saltados, hora de disparo) debe persistir entre cierres de la app.
- **FR-019**: Si el usuario cierra la app durante una rutina activa y la vuelve a abrir, debe encontrar la rutina en el mismo paso donde la dejó.
- **FR-019a**: El timer del paso debe correr en **wall-time real**: cuenta tiempo del reloj del sistema independientemente del estado de la app (foreground, background, pantalla apagada, otra app encima). Si el usuario sale 30 segundos y vuelve, debe ver el timer 30 segundos más cerca de cero que cuando salió. La notificación persistente debe reflejar el mismo tiempo restante que la pantalla principal en todo momento. El timer NO se pausa por pérdida de foreground.
- **FR-020**: Si han pasado más de 2 horas desde el disparo original de una rutina sin que el usuario la haya completado, la rutina debe marcarse como abandonada automáticamente y cerrarse. El sistema debe dejar de mostrar su pantalla full-screen y la app debe volver a "Ahora".
- **FR-021**: Tras un reinicio del dispositivo, si quedó una rutina activa y han pasado menos de 2 horas desde su disparo original, la rutina debe reanudarse en el paso donde quedó. Si pasaron más de 2 horas, debe marcarse como abandonada.
- **FR-021a**: Si la hora de disparo de una rutina cayó durante un período en que el dispositivo estaba apagado o reiniciándose, y han pasado **15 minutos o menos** desde la hora de disparo cuando el sistema vuelve a estar operativo, la rutina debe disparar igualmente con su retraso real. Si pasaron más de 15 minutos, la rutina se considera perdida ese día y se reprograma para el siguiente día a su hora habitual.

#### Sobre la superposición de rutinas

- **FR-022**: Si una rutina sigue activa cuando dispara la siguiente, la nueva NO debe tomar pantalla completa. En su lugar, debe emitir una notificación de "esperando" con el texto "[Nueva rutina] esperando — termina o cierra la actual".
- **FR-023**: Cuando el usuario completa o cierra la rutina actual, si hay una rutina "esperando", esta debe tomar pantalla completa inmediatamente.
- **FR-024**: Si una rutina queda en estado "esperando" por más de 30 minutos sin que el usuario cierre la rutina anterior, debe considerarse perdida (no se ejecuta) y reprogramarse para el día siguiente a su hora habitual.
- **FR-024a**: Cuando una rutina se pierde por superposición prolongada (per FR-024), la app debe emitir una notificación silenciosa (sin sonido, sin vibración, prioridad baja) con texto neutro del estilo "[Nombre de la rutina] no entró hoy. Mañana vuelve a su hora." Tocar la notificación debe abrir la app en la pantalla "Ahora".

#### Sobre la notificación persistente

- **FR-025**: Mientras una rutina está activa, la app debe mostrar una notificación persistente que muestre el nombre de la rutina, el paso actual y el tiempo restante del paso. La notificación debe ser visible en pantalla bloqueada.
- **FR-026**: Tocar la notificación persistente debe devolver al usuario a la pantalla de la rutina en el paso exacto donde quedó.
- **FR-026a**: El botón "back" del dispositivo, mientras la pantalla full-screen de Rutina en ejecución está visible, debe **minimizar la rutina a background** (no abandonarla). La rutina permanece activa con su notificación persistente intacta y con el timer corriendo en wall-time. Tocar la notificación persistente devuelve al usuario al paso exacto donde quedó. No existe en esta versión MVP un botón "cerrar rutina" explícito; para abandonar realmente, el usuario debe completar/saltar todos los pasos o esperar el timeout automático de 2h (FR-020).

#### Sobre la pantalla "Ahora"

- **FR-027**: La pantalla "Ahora" debe ser la pantalla principal que se abre por defecto cuando el usuario lanza la app (después del onboarding).
- **FR-028**: Si hay una rutina activa, "Ahora" debe mostrar el paso actual con su timer visual, los botones de acción (Ya lo hice / Posponer / Saltar) y el indicador "Paso X de Y" — el mismo contenido que la pantalla full-screen de rutina en ejecución.
- **FR-029**: Si no hay rutina activa pero quedan rutinas activadas pendientes en el día, "Ahora" debe mostrar el texto "Tiempo libre" y una lista de las próximas 1-3 rutinas del día (solo las activadas) con su hora.
- **FR-030**: Si ya han pasado todas las rutinas activadas del día, "Ahora" debe mostrar el texto "Día completo. Próxima: [primera rutina activada de mañana] a las [hora]".
- **FR-031**: La pantalla "Ahora" debe incluir botones contextuales para navegar a la Lista de rutinas y a la Vista del día completo.

#### Sobre las pantallas auxiliares

- **FR-032**: La Lista de rutinas debe mostrar las 5 rutinas en orden cronológico del día (08:00, 13:00, 17:30, 21:00, 23:30), cada una con: nombre, hora, número de pasos, duración total estimada, y switch on/off.
- **FR-033**: Tocar una card de rutina en la Lista (fuera del switch) debe navegar al Detalle de esa rutina.
- **FR-034**: El Detalle de rutina debe mostrar el nombre arriba con un botón regreso, los datos generales (hora, duración total, número de pasos), y la lista vertical de todos los pasos con su orden, título, duración y placeholder de imagen si aplica. No debe ofrecer ningún control de edición.
- **FR-035**: La Vista del día completo debe mostrar una timeline vertical con las rutinas activadas marcadas en sus horas. Las rutinas desactivadas no deben aparecer. Cada bloque debe ser proporcional a la duración real de la rutina. Debe haber una marca visual destacada de "ahora mismo" en la posición horaria actual. Tocar un bloque debe navegar al Detalle de esa rutina.

#### Sobre el onboarding

- **FR-036**: La primera vez que el usuario abre la app después de instalarla, debe mostrarse un onboarding de 3 sub-pantallas secuenciales: (1) Bienvenida con el nombre "Cauce" y explicación corta del concepto; (2) Permisos: primero diálogos nativos de runtime (notificaciones, alarmas exactas), luego sección "Configurar HyperOS" con botón que deep-linkea al checklist HyperOS heredado de feature 001; (3) Recomendación de empezar con solo la rutina matutina activada.
- **FR-037**: El onboarding solo debe aparecer la primera vez. En aperturas subsiguientes, la app debe abrir directamente en "Ahora", sin opción de volver a ver el onboarding desde ningún flujo.
- **FR-038**: La pantalla de permisos del onboarding debe ofrecer al usuario las opciones "Otorgar permisos" o "Después". "Otorgar permisos" presenta los diálogos nativos de runtime en secuencia (notificaciones, alarmas exactas); al completarlos, aparece dentro de la misma pantalla la sección "Configurar HyperOS" con un botón que deep-linkea al checklist HyperOS preexistente. "Después" salta toda la pantalla y avanza al paso 6.3. Independientemente de la elección, el flujo de onboarding continúa hasta llegar a "Ahora".

#### Sobre la apariencia y el lenguaje

- **FR-039**: La app debe usar exclusivamente tema oscuro. No debe ofrecer tema claro ni opción de cambio de tema en esta versión.
- **FR-040**: La app debe usar colores derivados del fondo de pantalla del usuario (dynamic color), no colores fijos del producto.
- **FR-041**: Todos los textos visibles al usuario deben usar lenguaje calmado, sin signos de exclamación efusivos, sin reproches, sin números rojos para indicar fallo, sin streaks, sin badges, sin puntos.
- **FR-042**: La densidad visual debe ser espaciosa, no compacta. Los botones de acción principal deben ser grandes y fáciles de tocar.

#### Sobre lo que la app NO hace

- **FR-043**: La app NO debe ofrecer crear, editar o borrar rutinas en esta versión.
- **FR-044**: La app NO debe mostrar estadísticas de cumplimiento, streaks, badges, puntos, comparaciones ni cualquier elemento de gamificación.
- **FR-045**: La app NO debe permitir configurar el tiempo del pre-aviso (fijo en 10 minutos) ni cualquier otro parámetro de comportamiento de rutinas en esta versión.
- **FR-046**: La app NO debe descargar contenido de internet ni comunicarse con servidores en esta versión.

### Key Entities

- **Rutina**: una secuencia ordenada de pasos que dispara a una hora fija del día. Tiene nombre, hora de disparo, estado activado/desactivado, conjunto ordenado de pasos. Las 5 rutinas son fijas (Matutina, Mediodía, Caminata, Cena, Nocturna).
- **Paso**: una acción concreta dentro de una rutina. Tiene orden, título, duración estimada en minutos, indicador de opcional o no, e indicador de si tiene imagen demostrativa asociada.
- **Estado de paso (durante ejecución)**: pendiente, completado, omitido por el usuario, o no aplicable (en el caso de pasos opcionales saltados).
- **Estado de rutina (durante ejecución)**: pendiente del día, activa, esperando turno por superposición, completada hoy, abandonada hoy, perdida hoy por superposición prolongada.
- **Día**: la jornada actual del usuario, con su conjunto de rutinas activadas y sus estados de ejecución. Se reinicia a medianoche.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Al instalar la app por primera vez, el usuario puede completar el onboarding y llegar a la pantalla "Ahora" en menos de 90 segundos (sin contar los diálogos nativos de permisos).
- **SC-002**: Al abrir la app durante una rutina activa o en estado "Tiempo libre", el usuario puede responder a la pregunta "¿qué toca ahora?" en menos de 2 segundos de lectura, sin navegar a otra pantalla.
- **SC-003**: La rutina matutina dispara automáticamente a las 08:00 con pantalla completa, sonido y vibración, en el 100% de los días en condiciones normales (dispositivo encendido, sin permisos revocados manualmente por el usuario después).
- **SC-004**: Tras un reinicio del dispositivo en cualquier momento de la noche (ej. 02:00), la rutina matutina dispara igual a las 08:00 sin necesidad de que el usuario abra la app.
- **SC-005**: Si el usuario inicia una rutina y luego cierra la app, al reabrir puede continuar en el paso donde quedó sin volver al primer paso.
- **SC-006**: El usuario puede completar una rutina de 12 pasos con un único tipo de gesto repetido ("Ya lo hice"), sin tener que descubrir gestos secundarios para el flujo normal.
- **SC-007**: Activar o desactivar una rutina desde la Lista persiste entre cierres de la app y se aplica al programar disparos.
- **SC-008**: La pantalla "Ahora" identifica correctamente cuál es la "próxima rutina del día" en el 100% de los momentos del día, contemplando rutinas desactivadas (las salta) y el cambio a "mañana" cuando ya pasaron todas las del día.
- **SC-009**: No se usa ningún mecanismo de gamificación, streaks, comparaciones, badges o lenguaje de culpa en ninguna pantalla de la app. Una revisión manual de todos los textos visibles confirma 0 violaciones.
- **SC-010**: El usuario puede usar la app durante 30 días consecutivos solo con los hábitos por defecto (matutina activada) sin necesidad de configurar nada más que activar las otras rutinas cuando se sienta listo.

## Assumptions

- **Adopción gradual del usuario**: el usuario va a activar las otras 4 rutinas según su propio ritmo durante semanas o meses; el default "solo matutina ON" no es un bug, es una decisión de producto.
- **5 rutinas son las del usuario real**: el contenido de las 5 rutinas (nombres, horas, pasos, duraciones) corresponde a la rutina personal del usuario único de la app. Cambios al contenido en versiones futuras requieren modificación del código fuente, no UI de edición.
- **Caminata "Volver a casa" se fusiona**: el paso 7 del prompt original ("Volver a casa — incluido arriba") no es un paso separado de 0 minutos; se fusiona conceptualmente con el paso anterior ("Salir a caminar"), de modo que Caminata tiene **11 pasos efectivos**, no 12.
- **Pasos opcionales — distinción de salto**: cuando un paso opcional es saltado, se registra como "no aplicable" para diferenciarlo del salto manual de un paso obligatorio (que se registra como "omitido"). Esta diferenciación es interna (sirve a futuras estadísticas no incluidas en esta feature) y se manifiesta en la UI como una marca visual sutil durante la ejecución.
- **Estado "Día completo" en "Ahora"**: este estado arranca cuando la última rutina activada del día termina, se abandona, se pierde por superposición, o pasa sin disparar (caso de rutina desactivada). Se resetea a la medianoche con la primera rutina activada del nuevo día como "próxima".
- **Reuso de infraestructura existente**: la feature reusa la infraestructura técnica de feature 001 (disparo de alarmas, pantalla full-screen sobre bloqueo, permisos HyperOS, abstracción de método de cierre). El detalle técnico de este reuso se documenta en plan.md, no aquí.
- **Imágenes demostrativas**: en esta versión se usan placeholders visuales estilizados (no imágenes reales). Las imágenes reales pueden llegar en una feature posterior. No hay descarga desde internet.
- **Dispositivo target**: POCO F5 con HyperOS. Otros dispositivos Android 14+ deberían funcionar pero no son target oficial de pruebas.
- **Un solo personaje usuario**: la app es de uso 100% personal. No hay multi-usuario, no hay autenticación, no hay cuenta, no hay sincronización entre dispositivos.
- **Sin red, sin cuentas, sin sincronización**: la app es 100% offline. Toda persistencia es local en el dispositivo.
- **Permisos críticos otorgados manualmente como fallback**: si el usuario rechaza permisos en el onboarding, la app sigue funcional pero las rutinas no dispararán a pantalla completa. La gestión avanzada de permisos HyperOS existente desde feature 001 sigue accesible.
- **Filosofía TDAH no es accidente del MVP**: los principios de "sin culpa, sin streaks, lenguaje calmado, una tarea por pantalla" son anclas permanentes del producto, no decisiones MVP que se relajan después.
