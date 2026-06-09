/* global React, Sym, BrandMark, FilledButton, TextButton, TonalButton */
const { useState: useStateOb } = React;

function Onboarding({ onFinish }) {
  const [i, setI] = useStateOb(0);
  const next = () => (i < 2 ? setI(i + 1) : onFinish());
  const slides = [Welcome, Permissions, StartSmall];
  const Slide = slides[i];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      {/* salto / skip */}
      <div style={{ display: 'flex', justifyContent: 'flex-end', padding: '8px 12px 0', height: 56 }}>
        {i < 2 && <TextButton onClick={onFinish} color="var(--md-on-surface-variant)">Saltar</TextButton>}
      </div>
      <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column' }}>
        <Slide next={next} onFinish={onFinish} />
      </div>
      {/* dots */}
      <div style={{ display: 'flex', justifyContent: 'center', gap: 8, padding: '8px 0 20px' }}>
        {[0, 1, 2].map(d => (
          <span key={d} style={{
            width: d === i ? 22 : 8, height: 8, borderRadius: 'var(--md-r-full)',
            background: d === i ? 'var(--md-primary)' : 'var(--md-surface-container-highest)',
            transition: 'width .3s ease, background .3s ease',
          }} />
        ))}
      </div>
    </div>
  );
}

/* 6.1 Bienvenida */
function Welcome({ next }) {
  return (
    <div style={{
      flex: 1, display: 'flex', flexDirection: 'column', justifyContent: 'center',
      alignItems: 'center', textAlign: 'center', padding: '0 32px',
    }}>
      <div style={{ flex: 1 }} />
      <BrandMark size={88} radius={26} />
      <div className="t-display-s" style={{ color: 'var(--md-on-surface)', marginTop: 28, letterSpacing: .5 }}>Cauce</div>
      <div className="t-body-l" style={{ color: 'var(--md-on-surface-variant)', marginTop: 16, maxWidth: 300, textWrap: 'pretty' }}>
        Tus rutinas, paso a paso. Cauce te muestra siempre <b style={{ color: 'var(--md-on-surface)', fontWeight: 600 }}>qué toca ahora</b> y te guía con calma — sin listas que abruman.
      </div>
      <div style={{ flex: 1 }} />
      <div style={{ width: '100%', padding: '0 0 12px' }}>
        <FilledButton large icon="arrow_forward" onClick={next}>Continuar</FilledButton>
      </div>
    </div>
  );
}

/* 6.2 Permisos */
function Permissions({ next }) {
  const perms = [
    { icon: 'notifications', t: 'Notificaciones', d: 'Para avisarte con calma cuando empieza una rutina.' },
    { icon: 'alarm', t: 'Alarmas y recordatorios', d: 'Para disparar cada rutina a su hora, aunque la app esté cerrada.' },
    { icon: 'mic', t: 'Micrófono', d: 'Para anotar ideas por voz más adelante (función futura).' },
  ];
  return (
    <div style={{ flex: 1, display: 'flex', flexDirection: 'column', padding: '0 28px' }}>
      <div style={{ flex: '0 0 auto', paddingTop: 8 }}>
        <div className="t-headline-m" style={{ color: 'var(--md-on-surface)', textWrap: 'balance' }}>
          Unos permisos para funcionar
        </div>
        <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 8 }}>
          Cauce solo los usa para guiarte a tiempo. Puedes cambiarlos cuando quieras.
        </div>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12, margin: '28px 0' }}>
        {perms.map(p => (
          <div key={p.t} style={{
            display: 'flex', gap: 14, padding: 16, borderRadius: 'var(--md-r-lg)',
            background: 'var(--md-surface-container-low)', alignItems: 'flex-start',
          }}>
            <div style={{
              width: 44, height: 44, borderRadius: 'var(--md-r-md)', flexShrink: 0,
              background: 'var(--md-secondary-container)', color: 'var(--md-on-secondary-container)',
              display: 'flex', alignItems: 'center', justifyContent: 'center',
            }}>
              <Sym name={p.icon} size={24} />
            </div>
            <div style={{ flex: 1 }}>
              <div className="t-title-m" style={{ color: 'var(--md-on-surface)' }}>{p.t}</div>
              <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2, textWrap: 'pretty' }}>{p.d}</div>
            </div>
          </div>
        ))}
      </div>
      <div style={{ flex: 1 }} />
      <div style={{ paddingBottom: 12 }}>
        <FilledButton large icon="check" onClick={next}>Otorgar permisos</FilledButton>
        <div style={{ display: 'flex', justifyContent: 'center', marginTop: 8 }}>
          <TextButton onClick={next} color="var(--md-on-surface-variant)">Después</TextButton>
        </div>
      </div>
    </div>
  );
}

/* 6.3 Empezar con poco */
function StartSmall({ onFinish }) {
  return (
    <div style={{ flex: 1, display: 'flex', flexDirection: 'column', padding: '0 32px', textAlign: 'center', alignItems: 'center' }}>
      <div style={{ flex: 1 }} />
      <div style={{
        width: 80, height: 80, borderRadius: 'var(--md-r-xl)',
        background: 'var(--md-primary-container)', color: 'var(--md-on-primary-container)',
        display: 'flex', alignItems: 'center', justifyContent: 'center',
      }}>
        <Sym name="wb_twilight" size={42} />
      </div>
      <div className="t-headline-m" style={{ color: 'var(--md-on-surface)', marginTop: 26, textWrap: 'balance' }}>
        Empieza con poco
      </div>
      <div className="t-body-l" style={{ color: 'var(--md-on-surface-variant)', marginTop: 14, maxWidth: 300, textWrap: 'pretty' }}>
        Hoy concéntrate solo en la <b style={{ color: 'var(--md-on-surface)', fontWeight: 600 }}>rutina matutina</b>. Cuando se sienta natural, el resto del día se irá sumando solo.
      </div>
      <div style={{
        marginTop: 22, padding: '12px 18px', borderRadius: 'var(--md-r-full)',
        background: 'var(--md-surface-container-low)', display: 'inline-flex', alignItems: 'center', gap: 10,
      }}>
        <Sym name="info" size={18} color="var(--md-tertiary)" />
        <span className="t-body-m" style={{ color: 'var(--md-on-surface-variant)' }}>Sin rachas. Sin culpa. A tu ritmo.</span>
      </div>
      <div style={{ flex: 1 }} />
      <div style={{ width: '100%', paddingBottom: 12 }}>
        <FilledButton large icon="check_circle" onClick={onFinish}>Entendido, empezar</FilledButton>
      </div>
    </div>
  );
}

Object.assign(window, { Onboarding });
