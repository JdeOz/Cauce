/* global React, ReactDOM, Sym, BrandMark, FilledButton, TonalButton, OutlinedButton, TextButton,
   VisualTimer, StepProgress, ImagePlaceholder, StateChip, RoutineCard, StepCard, TopBar, IconButton,
   ROUTINES, fmtDur */
const { useState, useEffect } = React;

/* ── Estructura: secciones y tarjetas ─────────────────────── */
function Section({ id, num, title, desc, children }) {
  return (
    <section id={id} className="ds-section">
      <div className="ds-section-head">
        <span className="ds-num">{num}</span>
        <div>
          <h2 className="ds-h2">{title}</h2>
          {desc && <p className="ds-desc">{desc}</p>}
        </div>
      </div>
      {children}
    </section>
  );
}
function Card({ title, span, dark, children, note }) {
  return (
    <div className={'ds-card' + (dark ? ' on-dark' : '')} style={span ? { gridColumn: `span ${span}` } : null}>
      {title && <div className="ds-card-title">{title}</div>}
      <div className="ds-card-body">{children}</div>
      {note && <div className="ds-card-note">{note}</div>}
    </div>
  );
}

/* ── Color ────────────────────────────────────────────────── */
function Swatch({ name, token, on }) {
  return (
    <div className="ds-swatch">
      <div className="ds-swatch-chip" style={{ background: `var(${token})`, color: `var(${on})` }}>Aa</div>
      <div className="ds-swatch-meta">
        <div className="ds-swatch-name">{name}</div>
        <code className="ds-swatch-token">{token}</code>
      </div>
    </div>
  );
}
function ColorSection() {
  const roles = [
    ['Primary', '--md-primary', '--md-on-primary'],
    ['Primary container', '--md-primary-container', '--md-on-primary-container'],
    ['Secondary', '--md-secondary', '--md-on-secondary'],
    ['Secondary container', '--md-secondary-container', '--md-on-secondary-container'],
    ['Tertiary', '--md-tertiary', '--md-on-tertiary'],
    ['Tertiary container', '--md-tertiary-container', '--md-on-tertiary-container'],
    ['Error', '--md-error', '--md-on-error'],
    ['Error container', '--md-error-container', '--md-on-error-container'],
  ];
  const surfaces = [
    ['Surface', '--md-surface'], ['Surf. container lowest', '--md-surface-container-lowest'],
    ['Surf. container low', '--md-surface-container-low'], ['Surf. container', '--md-surface-container'],
    ['Surf. container high', '--md-surface-container-high'], ['Surf. container highest', '--md-surface-container-highest'],
  ];
  return (
    <Section id="color" num="01" title="Color — Material You (dynamic)"
      desc="Esquema oscuro derivado de una semilla verde. En la app real, estos valores provienen de colorScheme.* y se adaptan al wallpaper del usuario. Nunca se usan colores fijos.">
      <div className="ds-grid">
        <Card title="Roles principales" span={2}>
          <div className="ds-swatch-grid">
            {roles.map(([n, t, o]) => <Swatch key={t} name={n} token={t} on={o} />)}
          </div>
        </Card>
        <Card title="Superficies (elevación tonal)" span={2}>
          <div className="ds-surf-row">
            {surfaces.map(([n, t]) => (
              <div key={t} className="ds-surf">
                <div className="ds-surf-chip" style={{ background: `var(${t})` }} />
                <div className="ds-surf-name">{n}</div>
              </div>
            ))}
          </div>
          <div className="ds-card-note" style={{ marginTop: 14 }}>
            En tema oscuro la jerarquía se construye con superficies cada vez más claras, no con sombras fuertes.
          </div>
        </Card>
      </div>
    </Section>
  );
}

/* ── Tipografía ───────────────────────────────────────────── */
function TypeSection() {
  const scale = [
    ['Display Small', 't-display-s', 'Tiempo libre'],
    ['Headline Large', 't-headline-l', 'Rutina completada'],
    ['Headline Medium', 't-headline-m', '¿Qué toca ahora?'],
    ['Title Large', 't-title-l', 'Rutina matutina'],
    ['Title Medium', 't-title-m', 'Mini-estiramientos posturales'],
    ['Body Large', 't-body-l', 'Cauce te guía con calma, paso a paso.'],
    ['Body Medium', 't-body-m', '12 pasos · 1 h · empieza a las 08:00'],
    ['Label Large', 't-label-l', 'PASO 6 DE 12'],
  ];
  return (
    <Section id="type" num="02" title="Tipografía — Roboto Flex"
      desc="Escala tipográfica estándar de Material 3. Roboto Flex es la fuente variable por defecto del sistema.">
      <Card>
        <div className="ds-type-list">
          {scale.map(([n, cls, sample]) => (
            <div key={cls} className="ds-type-row">
              <div className="ds-type-label">{n}<code>.{cls}</code></div>
              <div className={cls} style={{ color: 'var(--md-on-surface)' }}>{sample}</div>
            </div>
          ))}
        </div>
      </Card>
    </Section>
  );
}

/* ── Forma + espaciado ────────────────────────────────────── */
function ShapeSection() {
  const radii = [['XS', '4px'], ['Small', '8px'], ['Medium', '12px'], ['Large', '16px'], ['XL', '28px'], ['Full', '999px']];
  return (
    <Section id="shape" num="03" title="Forma y espaciado"
      desc="Radios de esquina M3 y rejilla de espaciado base de 4 dp. Densidad espaciosa: respiración generosa entre elementos.">
      <div className="ds-grid">
        <Card title="Corner radius" span={2}>
          <div className="ds-radii">
            {radii.map(([n, v]) => (
              <div key={n} className="ds-radius">
                <div className="ds-radius-box" style={{ borderRadius: v === '999px' ? 24 : v }} />
                <div className="ds-radius-meta"><b>{n}</b><span>{v}</span></div>
              </div>
            ))}
          </div>
        </Card>
        <Card title="Escala de espaciado (×4 dp)" span={2}>
          <div className="ds-spacing">
            {[4, 8, 12, 16, 24, 32].map(v => (
              <div key={v} className="ds-space-row">
                <div className="ds-space-bar" style={{ width: v * 2 }} />
                <span>{v} dp</span>
              </div>
            ))}
          </div>
        </Card>
      </div>
    </Section>
  );
}

/* ── Botones ──────────────────────────────────────────────── */
function ButtonSection() {
  return (
    <Section id="buttons" num="04" title="Botones de acción"
      desc="Jerarquía clara: una sola acción primaria grande por pantalla (ergonomía de pulgar, ≥56 dp). Acciones secundarias en texto, sin compitir por atención.">
      <div className="ds-grid">
        <Card title="Filled · acción primaria (large)" note="‘Ya lo hice’, ‘Empezar’, ‘Continuar’. 56 dp de alto.">
          <div className="ds-stack"><FilledButton large icon="check">Ya lo hice</FilledButton></div>
        </Card>
        <Card title="Tonal · opción rápida" note="Posponer +5 / +10 min.">
          <div className="ds-row3">
            <TonalButton style={{ width: 'auto', flex: 1 }}>+5 min</TonalButton>
            <TonalButton style={{ width: 'auto', flex: 1 }}>+10 min</TonalButton>
          </div>
        </Card>
        <Card title="Outlined · navegación discreta" note="‘Ver todas las rutinas’.">
          <div className="ds-stack"><OutlinedButton icon="format_list_bulleted">Ver todas las rutinas</OutlinedButton></div>
        </Card>
        <Card title="Text · acción secundaria" note="‘Posponer’, ‘Saltar paso’ — presentes pero sin culpa.">
          <div className="ds-row3" style={{ justifyContent: 'flex-start' }}>
            <TextButton icon="snooze">Posponer</TextButton>
            <TextButton icon="skip_next" color="var(--md-on-surface-variant)">Saltar paso</TextButton>
          </div>
        </Card>
      </div>
    </Section>
  );
}

/* ── Timer + progreso ─────────────────────────────────────── */
function TimerSection() {
  const [rem, setRem] = useState(95);
  useEffect(() => {
    const id = setInterval(() => setRem(r => (r <= 0 ? 240 : r - 1)), 1000);
    return () => clearInterval(id);
  }, []);
  return (
    <Section id="timer" num="05" title="Timer visual e indicadores de progreso"
      desc="El tiempo es tangible sin leer números: el anillo se vacía a medida que avanza el paso. Cuando queda poco, vira a tono terciario. Siempre acompañado del número.">
      <div className="ds-grid">
        <Card title="Timer — anillo que se vacía (vivo)" note="Cambia de color al acercarse al final. El número siempre presente.">
          <div className="ds-center"><VisualTimer total={240} remaining={rem} size={200} label="del paso" /></div>
        </Card>
        <Card title="Estados del timer">
          <div className="ds-center" style={{ gap: 28 }}>
            <div style={{ textAlign: 'center' }}>
              <VisualTimer total={240} remaining={170} size={120} stroke={9} label="" />
              <div className="ds-mini-label">En curso</div>
            </div>
            <div style={{ textAlign: 'center' }}>
              <VisualTimer total={240} remaining={20} size={120} stroke={9} label="" />
              <div className="ds-mini-label">Por terminar</div>
            </div>
            <div style={{ textAlign: 'center' }}>
              <VisualTimer total={240} remaining={120} size={120} stroke={9} label="" paused />
              <div className="ds-mini-label">En pausa</div>
            </div>
          </div>
        </Card>
        <Card title="Progreso segmentado — ‘Paso X de Y’" span={2} note="Visual + textual. Cada segmento es un paso de la rutina.">
          <div style={{ maxWidth: 360, margin: '0 auto' }}>
            <StepProgress current={5} total={12} />
          </div>
        </Card>
      </div>
    </Section>
  );
}

/* ── Tarjetas + chips ─────────────────────────────────────── */
function CardsSection() {
  const r = ROUTINES[0];
  return (
    <Section id="cards" num="06" title="Tarjetas, chips y barras"
      desc="Componentes reutilizables que aparecen en varias pantallas. La Routine Card muestra resumen (nunca pasos); la Step Card vive en el detalle.">
      <div className="ds-grid">
        <Card title="Routine Card — estados" span={2}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12, maxWidth: 380, margin: '0 auto' }}>
            <RoutineCard routine={r} state="active" progressStep={5} />
            <RoutineCard routine={ROUTINES[1]} state="next" />
            <RoutineCard routine={ROUTINES[2]} state="later" />
            <RoutineCard routine={ROUTINES[3]} state="done" />
          </div>
        </Card>
        <Card title="Step Card — estados" span={2}>
          <div style={{ background: 'var(--md-surface-container-low)', borderRadius: 16, padding: 6, maxWidth: 380, margin: '0 auto' }}>
            <StepCard step={r.steps[1]} index={1} status="done" />
            <StepCard step={r.steps[9]} index={9} status="current" />
            <StepCard step={r.steps[7]} index={7} status="pending" />
          </div>
        </Card>
        <Card title="Chips de estado">
          <div className="ds-row3" style={{ flexWrap: 'wrap', justifyContent: 'flex-start', gap: 10 }}>
            <StateChip state="active" /><StateChip state="next" /><StateChip state="done" /><StateChip state="later" />
          </div>
        </Card>
        <Card title="Top App Bar" note="Título a la izquierda o centrado; back + acciones según la pantalla.">
          <div style={{ background: 'var(--md-surface-container-low)', borderRadius: 12, overflow: 'hidden' }}>
            <TopBar title="Mis rutinas" onBack={() => {}} actions={[{ icon: 'calendar_view_day' }]} />
          </div>
        </Card>
        <Card title="Placeholder de imagen demostrativa" span={2} note="Para pasos como estiramientos. Textura sutil + caption monoespaciada hasta tener la imagen real.">
          <div style={{ maxWidth: 320, margin: '0 auto' }}><ImagePlaceholder caption="estiramiento postural" height={130} /></div>
        </Card>
      </div>
    </Section>
  );
}

/* ── Futuro: NavigationBar ────────────────────────────────── */
function FutureSection() {
  const items = [['Ahora', 'play_circle', true], ['Día', 'calendar_view_day', false], ['Rutinas', 'format_list_bulleted', false], ['Ideas', 'lightbulb', false]];
  return (
    <Section id="future" num="07" title="Preparado para crecer"
      desc="Hoy la app no tiene navegación inferior (6 pantallas, navegación contextual). El layout deja el espacio reservado para una NavigationBar de M3 cuando lleguen Dashboard, Modo Pensamiento y Tareas.">
      <Card title="NavigationBar M3 (futura · referencia)" note="No se implementa en esta versión. Mostrada solo para validar que la composición de cada pantalla la admite sin rediseñar.">
        <div style={{ maxWidth: 380, margin: '0 auto', background: 'var(--md-surface-container)', borderRadius: 16, padding: '12px 8px', display: 'flex', justifyContent: 'space-around' }}>
          {items.map(([label, icon, active]) => (
            <div key={label} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4, opacity: active ? 1 : .6 }}>
              <div style={{ padding: '4px 18px', borderRadius: 999, background: active ? 'var(--md-secondary-container)' : 'transparent', color: active ? 'var(--md-on-secondary-container)' : 'var(--md-on-surface-variant)' }}>
                <Sym name={icon} size={24} fill={active} />
              </div>
              <span className="t-label-m" style={{ color: active ? 'var(--md-on-surface)' : 'var(--md-on-surface-variant)', textTransform: 'none' }}>{label}</span>
            </div>
          ))}
        </div>
      </Card>
    </Section>
  );
}

/* ── Principios de diseño ─────────────────────────────────── */
function PrinciplesSection() {
  const ps = [
    ['visibility', 'Estado siempre visible', '“¿Qué toca ahora?” respondido en menos de 2 segundos al abrir.'],
    ['hourglass_empty', 'Tiempo tangible', 'El anillo hace visible el paso del tiempo, no solo números.'],
    ['splitscreen', 'Una tarea por pantalla', 'Mínimo cognitivo. Cada pantalla pide una sola cosa.'],
    ['favorite', 'Fallo perdonado', 'Sin rachas, sin rojos, sin “fallaste”. Lenguaje calmado.'],
    ['do_not_disturb_on', 'Sin gamificación', 'Nada de puntos, badges ni comparaciones.'],
    ['touch_app', 'Acción grande y obvia', 'Botón primario ≥56 dp, pensado para el pulgar.'],
  ];
  return (
    <Section id="principles" num="00" title="Principios de diseño"
      desc="Pensado para un cerebro con TDAH adulto. Estos principios gobiernan cada decisión de las pantallas y componentes.">
      <div className="ds-principles">
        {ps.map(([icon, t, d]) => (
          <div key={t} className="ds-principle">
            <div className="ds-principle-ic"><Sym name={icon} size={24} color="var(--md-on-primary-container)" /></div>
            <div className="t-title-m" style={{ color: 'var(--md-on-surface)', marginTop: 12 }}>{t}</div>
            <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 4, textWrap: 'pretty' }}>{d}</div>
          </div>
        ))}
      </div>
    </Section>
  );
}

function DS() {
  const nav = [
    ['principles', 'Principios'], ['color', 'Color'], ['type', 'Tipografía'], ['shape', 'Forma'],
    ['buttons', 'Botones'], ['timer', 'Timer'], ['cards', 'Tarjetas'], ['future', 'Futuro'],
  ];
  return (
    <div className="ds-root">
      <header className="ds-top">
        <div className="ds-top-inner">
          <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
            <BrandMark size={44} radius={13} />
            <div>
              <div className="ds-brand">Cauce — Sistema de diseño</div>
              <div className="ds-brand-sub">Material 3 · tema oscuro · dynamic color · Android 14+</div>
            </div>
          </div>
          <a className="ds-cta" href="Cauce - Prototipo.html">
            <span className="material-symbols-outlined" style={{ fontSize: 18 }}>smartphone</span>
            Abrir prototipo navegable
          </a>
        </div>
        <nav className="ds-nav">
          {nav.map(([id, label]) => <a key={id} href={'#' + id}>{label}</a>)}
        </nav>
      </header>
      <main className="ds-main">
        <PrinciplesSection />
        <ColorSection />
        <TypeSection />
        <ShapeSection />
        <ButtonSection />
        <TimerSection />
        <CardsSection />
        <FutureSection />
        <footer className="ds-footer">Cauce · prototipo de diseño · contenido de muestra con las 5 rutinas reales</footer>
      </main>
    </div>
  );
}

ReactDOM.createRoot(document.getElementById('root')).render(<DS />);
