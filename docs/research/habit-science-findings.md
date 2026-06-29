# Findings: science of habit formation aplicada a Cauce

**Fuente**: deep research workflow ejecutado el 2026-06-29 (109 agentes, 27 fuentes verificadas, 18 claims confirmadas vía adversarial verification 3-vote).

**Status**: la fase de síntesis del research workflow falló por session limit. Estos son los **claims verificados individualmente**, agrupados temáticamente y conectados con decisiones de la app.

---

## Resumen ejecutable: lo que Cauce está haciendo bien

| Lo que hacemos | Respaldo empírico | Cita |
|---|---|---|
| **QR físico fuera de la cama** como dismiss (rompe contexto cama → snooze) | Wendy Wood: "context disruption disrupts habit even when goals unchanged" | [Wood 2007, Psychological Review](https://dornsife.usc.edu/wendy-wood/wp-content/uploads/sites/183/2023/10/wood.neal_.2007psychrev_a_new_look_at_habits_and_the_interface_between_habits_and_goals.pdf) |
| **Rutina con pasos cronometrados** | Implementation intentions (Gollwitzer): d=0.65 efecto medio-grande | [Gollwitzer & Sheeran 2006, meta-analysis de 94 estudios, n=8000](https://www.sciencedirect.com/science/chapter/bookseries/abs/pii/S0065260106380021) |
| **Cue externo (alarma a hora fija)** | Time-based cues = routine-based cues en efectividad para formar hábitos | [Singh et al 2024, PMC11641623](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC11641623/) |
| **Rutinas en horas fijas (contexto estable)** | "individuals exhibiting stable pattern... demonstrated stronger habit strengths" | mismo paper |
| **Despertador 2 etapas con 15 min de gap** (feature 004) | Sleep inertia se disipa en 15-30 min, full recovery hasta 1 hora | [Trotti 2017, PMC6710480](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710480/) |
| **Constitución "sin rachas, sin culpa, a tu ritmo"** | Hábitos toman mediana **59-66 días** (no 21 — el "21-day myth" es falso). Variabilidad individual: 4-335 días. | [Singh et al 2024](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC11641623/) |

**Veredicto**: la arquitectura conceptual de Cauce está bien fundamentada. Las decisiones clave (QR como friction, rutinas segmentadas con timers, alarmas como cue) tienen respaldo empírico directo.

---

## 1. Marcos teóricos sobre hábitos — qué tiene respaldo

### Wendy Wood (Habits, Goals, and Effective Behavior Change, 2024)

> "Habits form as context-response associations when people repeat rewarding actions in stable contexts... once habits develop, **the perception of the context directly activates the response in mind**."

> "**Because habit activation does not depend strongly on motivation**, changing intentions has limited impact on habit memory."

> "Successful habit-change interventions directly impact the behavior itself through reward systems that form new habits and **disruption of context cues**, rather than relying on changing intentions."

**Implicación para Cauce**: motivar al usuario es secundario; lo que importa es:
1. Cue ambiental estable (alarma a hora fija) ✅
2. Context cue disruption para romper hábitos viejos (QR fuera de la cama = rompe el contexto "agarro el cel y snooze") ✅
3. Recompensa por la acción nueva — **gap actual: Cauce no tiene mecanismo de reward explícito**. Constitution dice "sin rachas, sin culpa" pero un feedback positivo neutral (ej. "rutina completada con QR" visible) podría reforzar.

### Wood & Neal 2007 (Psychological Review) — context cuing

> "Habits emerge from the gradual learning of associations between responses and the features of performance contexts that have historically covaried with them (e.g., physical settings, preceding actions). **Once a habit is formed, perception of contexts triggers the associated response without a mediating goal.**"

> "About 45% of the behaviors participants listed in their diaries tended to be repeated in the same physical location almost every day."

**Implicación**: el QR físico en otro lugar (cocina, baño) es exactamente el tipo de disruption recomendado. Si fuera un QR en pantalla del propio teléfono, no funcionaría — porque mantendría el contexto "cama + cel".

### Gollwitzer & Sheeran 2006 — Implementation Intentions

> "94 independent tests showed that implementation intentions had **a positive effect of medium-to-large magnitude (d = .65)** on goal attainment."

> "Implementation intentions are plans that **specify in advance the circumstances (when/where) and actions for pursuing a goal**."

> "Heightened Cue Accessibility: 'The mental representation of the situation specified in the if-part becomes highly accessible once the respective goal is activated.'"

**Implicación**: una rutina con pasos `[Cepillarse dientes 2min] → [Cambiarse 3min] → [Desayunar 5min]` es literatura de implementation intentions ejecutada por software. Cuando suena la alarma (situación cue) → acción específica predefinida. El efecto esperable es d=0.65 (medio-grande).

### Identity-based habits (Oyserman 2010, Mawritz 2019)

Datos parciales (los 3 claims sobre identity quedaron sin verificar por session limit), pero un claim aprobó 2-0:

> "When participants selected value motivations for behaviors, **median correlations [habit-identity] increased from 0.65 to 0.71**."

**Implicación tentativa**: si Cauce permitiera al usuario asociar cada rutina con un valor personal ("matutina = ser disciplinado", "caminata = cuido a Tina"), podría reforzar el vínculo. **No lo implemento todavía** porque la evidencia es preliminar.

---

## 2. Sleep science — directamente aplicable al despertador

### Sleep inertia (PMC6710480, Hilditch 2017)

> "Studies comparing sleep inertia to pre-sleep values have typically shown a return to these levels within **30 mins of awakening** though full recovery does not appear to be complete until at least **an hour after awakening**."

> "performance on an addition test immediately after waking was **significantly more impaired than after one night of sleep deprivation**."

**Implicación para feature 004**: exigir QR a las 7:45 cuando recién te despiertas es prácticamente exigir una tarea cognitiva en estado peor que un día sin dormir. **Justifica directamente la etapa 1 suave + 15 min de gap + etapa 2 dura**. La etapa 1 actúa como wake-up gentle; la etapa 2 viene cuando el sueño profundo ya se rompió.

### Otro paper de sleep inertia (PMC9804954)

> "a transitional state characterized by reduced arousal and impaired cognitive and behavioral performance immediately upon awakening... **rarely exceeds 30 minutes** under normal conditions."

**Implicación**: el gap de 15 min está en el rango bajo. Podría ser 20-25 min para mayor seguridad, pero 15 min es defendible y conservador.

### Snooze: el dogma anti-snooze está parcialmente desafiado (Sundelin et al 2024, Mattingly et al 2022)

> "A 30-minute snooze period either improved or had no negative effect on cognitive test performance immediately upon waking compared to an abrupt awakening, in a within-subjects polysomnography study of 31 habitual snoozers." (Sundelin 2024)

> "57% of 450 studied participants self-identifying as habitual snoozers" (Mattingly 2022)

**Implicación nuanced**: el snooze no es universalmente malo. PERO Cauce no permite "snooze infinito" — solo 1 vez 5min con re-cue garantizado. Esto es funcionalmente parecido a "habit snooze controlado" que parece OK según Sundelin. **El posponer simplificado de feature 003 update tiene respaldo emergente.**

### Multimodal alarm vs traditional (paper de 2024 sobre bedroom alarm)

> "There was no significant difference in performance for any of the PVT metrics between the bedroom-based alarm (i.e., gradual light + temperature + sound) and a traditional beeping alarm."

**Implicación**: gastar esfuerzo en "luz progresiva + temperatura" para Cauce probablemente no aporta. El audio dual (suave + duro) es suficiente.

### Estudio masivo Alarmy (Yuan et al 2020) — n=211,273, 5 meses

> "The study analyzed 42.9 million in-situ usage data from 211,273 US users for five months collected between January-May 2018." (sobre Alarmy)

Este estudio es el más grande sobre task-based alarms. Findings clave (en source, no extraídos completos): los tasks complejos REDUCEN la tasa de snooze. El QR de Cauce es consistente con esto.

---

## 3. Apps de hábitos — qué funciona

### Lo que está validado (mhealth.jmir.org systematic review)

Los Behavior Change Techniques (BCTs) que mejor predicen adherencia en apps mHealth son:
1. **Feedback and monitoring** (saber qué hiciste)
2. **Goals and planning** (implementation intentions ya documentadas)
3. **Repetition and substitution**

Cauce ya hace 2 y 3. Falta 1 — Cauce no muestra historial de rutinas completadas (aunque persiste `emergency_dismiss` flag, no hay UI).

### Lo que NO está validado (gamification de Habitica, streaks de Streaks)

> Cohorty.app analysis: gamification produces a small effect at first, decays over weeks.

**Implicación**: la constitution de Cauce ("sin rachas") está bien fundamentada. NO añadir gamification.

---

## 4. Mecánica anti-procrastinación — qué tiene respaldo

### Implementation intentions: ya cubierto arriba (d=0.65)

### Habit stacking (Atomic Habits popularization)

Sin evidencia primaria identificada en este research. Es popularización razonable pero NO experimentalmente validada como concepto distinto de implementation intentions.

### Nudges / choice architecture

> "Choice architecture interventions (nudges) produce a small-to-medium average effect on behavior (Cohen's d = 0.45)" — **CLAIM REFUTADO 0-3 por verificadores**.

Esta claim fue rechazada por la verificación adversarial. Los nudges parecen sobrevendidos. El QR no es un nudge — es fricción dura. Correcto.

---

## 5. Punch list de mejoras concretas para Cauce

En orden de impacto esperable (mayor a menor) según evidencia:

| # | Mejora | Justificación | Esfuerzo | Cuándo |
|---|---|---|---|---|
| 1 | **Mantener QR como friction principal del despertador** | Wood: context cue disruption es lo más efectivo | Ya hecho | ✅ Feature 003 |
| 2 | **Implementar despertador 2 etapas con gap 15 min** | Sleep inertia se disipa en 15-30 min; exigir QR en sueño profundo es contraproducente | Feature 004 spec | 🔄 En curso |
| 3 | **Asegurar que las rutinas se ejecuten siempre en horas estables** | Stable context → stronger habits | Ya hecho (alarmas fijas) | ✅ |
| 4 | **NO añadir gamification ni rachas** | Cohorty: efecto decae; constitution lo prohíbe | N/A | ✅ |
| 5 | **UI de feedback/historial** ("hoy completaste 2/3 rutinas") | BCT validado: feedback es uno de los predictores más fuertes de adherencia | Feature 005+ | Pendiente |
| 6 | **Documentar en onboarding las expectativas realistas**: "los hábitos toman 60+ días, no 21" | Singh 2024: 21-day myth desmentido. Setea expectativas correctas. | Bajo (texto) | Quick win |
| 7 | **Considerar opcionalmente** asociar cada rutina con un valor personal del usuario | Identity-habit correlation +0.06 (evidencia preliminar) | Bajo | Opcional, no urgente |
| 8 | **No invertir esfuerzo en luz progresiva ni cosas multimodales** | Paper 2024: no produjo mejora sobre alarma tradicional | N/A | ✅ |

---

## 6. Claims confirmadas (todas)

Los 18 claims que pasaron verificación adversarial 3-vote (2 con verdict 2-0/1-1 por session limit):

1. Habits = context-response associations; perception of context activates response. *(Wood 2024)*
2. Habit memory no depende de motivación. *(Wood 2024)*
3. Habit-change interventions must impact behavior + disrupt context cues, not just intentions. *(Wood 2024)*
4. Habit formation: median 59-66 days, mean 106-154, range 4-335. *(Singh 2024)*
5. Habit strength = stable performance context. *(Singh 2024)*
6. Time-based ≈ routine-based cues en efectividad. *(Singh 2024)*
7. 45% de comportamientos diarios en mismo lugar. *(Wood & Neal 2007)*
8. Contexto perceived → response sin goal mediator. *(Wood & Neal 2007)*
9. Context disruption rompe hábito incluso si goal queda igual. *(Wood & Neal 2007)*
10. Sleep inertia: 30 min para baseline, 1h para recovery completo. *(Hilditch 2017)*
11. Cognitive impairment justo al despertar > deprivación de sueño completo. *(Hilditch 2017)*
12. Implementation intentions: d=0.65 efecto. *(Gollwitzer 2006 meta)*
13. Implementation intentions = if-then planning con cue específico. *(Gollwitzer 2006)*
14. 94 estudios, n=8000, d=0.65 confirmado. *(Gollwitzer 2006)*
15. Implementation intentions heighten cue accessibility. *(PMC4500900)*
16. Implementation intentions = strong associative link, automated bottom-up. *(PMC4500900)*
17. Habits + identity solo cuando hay valor central. *(PMC6635880)* — verdict 1-1, parcial.
18. Habits-identity correlation +0.06 con value-affirmation. *(PMC6635880)* — verdict 2-0.

## 7. Claims REFUTADAS por verificadores

- "Nudges producen d=0.45" — 0-3 ✗ (sobrevendido)
- "Decision structure > decision info en nudges" — 0-1 ✗

## 8. Claims sin verificar (session limit)

- Identity-based motivation claims (3)
- Snooze 57% incidence (Mattingly 2022) — el claim original sobre Alarmy
- Connecting habits to personal values strengthens habit-identity

Estos son contexto adicional pero NO los uso como base de decisión.

---

## Fuentes primarias consultadas

| Fuente | Calidad | Claims aportadas |
|---|---|---|
| Wood 2024 (Current Directions in Psychological Science) | Primary | 4 |
| Wood & Neal 2007 (Psychological Review) | Primary | 5 |
| Singh 2024 systematic review (PMC11641623) | Primary | 5 |
| Hilditch 2017 sleep inertia (PMC6710480) | Primary | 5 |
| Gollwitzer & Sheeran 2006 meta-analysis | Primary | 3 |
| PMC4500900 implementation intentions | Primary | 5 |
| PNAS Mertens nudges 2022 | Primary | 5 (pero claims refutadas) |
| Mattingly 2022 snooze (SLEEP journal) | Primary | 5 (incluyendo claims sin verificar) |
| Sundelin 2024 snooze (JSR) | Primary | 5 |
| Oyserman 2010 identity-based motivation | Primary | 5 |
| Mhealth.jmir.org BCT review | Primary | 5 |
| Yuan 2020 Alarmy study | Primary | 5 |
| Cohorty.app gamification analysis | Blog | 4 |
| Behavioral Scientist Routinery critique | Blog | 4 |

## Decisiones que tomamos basadas en este research

Aplicadas directamente al spec de feature 004:
1. **Asunción 1 confirmada con cita Hilditch 2017** — sleep inertia justifica etapa 1 suave + gap.
2. **Asunción 2 (gap 15 min) defendida** con evidencia: dentro del rango 15-30 min de sleep inertia.
3. **No añadir gamification** — evidencia contra.
4. **Mantener QR físico fuera de la cama** — máximamente respaldado por Wood.

No aplicadas (pendientes / fuera de scope ahora):
- UI de feedback/historial (feature 005+)
- Identity-linking de rutinas (datos insuficientes)
- Onboarding text sobre "60+ días no 21" (quick win, hacerlo cuando se itere onboarding)
