/* global React */
const { useState, useEffect, useRef } = React;

/* ── Icono Material Symbols ───────────────────────────────── */
function Sym({ name, size = 24, fill = false, color, weight, style = {}, className = '' }) {
  return (
    <span
      className={`material-symbols-outlined ${fill ? 'fill' : ''} ${className}`}
      style={{
        fontSize: size,
        color: color || 'inherit',
        lineHeight: 1,
        fontVariationSettings: `'FILL' ${fill ? 1 : 0}, 'wght' ${weight || 400}, 'GRAD' 0, 'opsz' ${size}`,
        ...style,
      }}
    >{name}</span>
  );
}

/* ── Marca / logo de Cauce ────────────────────────────────── */
function BrandMark({ size = 48, radius }) {
  return (
    <div style={{
      width: size, height: size, borderRadius: radius != null ? radius : size * 0.3,
      background: 'var(--md-primary-container)',
      display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0,
    }}>
      <Sym name="waves" size={size * 0.56} color="var(--md-on-primary-container)" />
    </div>
  );
}

/* ── Botones Material 3 ───────────────────────────────────── */
function btnBase(large) {
  return {
    display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 8,
    border: 'none', cursor: 'pointer', fontFamily: 'var(--md-font)',
    fontSize: large ? 16 : 14, fontWeight: 500, letterSpacing: large ? .15 : .1,
    height: large ? 56 : 40, padding: large ? '0 28px' : '0 24px',
    borderRadius: 'var(--md-r-full)', width: '100%', maxWidth: '100%',
    transition: 'filter .15s ease, background .15s ease, transform .08s ease',
    WebkitTapHighlightColor: 'transparent',
  };
}
function FilledButton({ children, icon, onClick, large, disabled, style = {} }) {
  return (
    <button onClick={onClick} disabled={disabled}
      onMouseDown={e => e.currentTarget.style.transform = 'scale(.985)'}
      onMouseUp={e => e.currentTarget.style.transform = 'scale(1)'}
      onMouseLeave={e => e.currentTarget.style.transform = 'scale(1)'}
      style={{
        ...btnBase(large),
        background: disabled ? 'rgba(224,228,219,.12)' : 'var(--md-primary)',
        color: disabled ? 'rgba(224,228,219,.38)' : 'var(--md-on-primary)',
        boxShadow: disabled ? 'none' : 'var(--md-elev-1)',
        cursor: disabled ? 'default' : 'pointer',
        ...style,
      }}>
      {icon && <Sym name={icon} size={large ? 22 : 18} fill />}
      {children}
    </button>
  );
}
function TonalButton({ children, icon, onClick, large, style = {} }) {
  return (
    <button onClick={onClick}
      onMouseDown={e => e.currentTarget.style.transform = 'scale(.985)'}
      onMouseUp={e => e.currentTarget.style.transform = 'scale(1)'}
      onMouseLeave={e => e.currentTarget.style.transform = 'scale(1)'}
      style={{
        ...btnBase(large),
        background: 'var(--md-secondary-container)',
        color: 'var(--md-on-secondary-container)',
        ...style,
      }}>
      {icon && <Sym name={icon} size={large ? 22 : 18} />}
      {children}
    </button>
  );
}
function OutlinedButton({ children, icon, onClick, large, style = {} }) {
  return (
    <button onClick={onClick}
      style={{
        ...btnBase(large),
        background: 'transparent', color: 'var(--md-primary)',
        border: '1px solid var(--md-outline-variant)',
        ...style,
      }}>
      {icon && <Sym name={icon} size={large ? 22 : 18} />}
      {children}
    </button>
  );
}
function TextButton({ children, icon, onClick, style = {}, color }) {
  return (
    <button onClick={onClick}
      style={{
        display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 8,
        border: 'none', background: 'transparent', cursor: 'pointer',
        fontFamily: 'var(--md-font)', fontSize: 14, fontWeight: 500, letterSpacing: .1,
        height: 40, padding: '0 12px', borderRadius: 'var(--md-r-full)',
        color: color || 'var(--md-primary)', WebkitTapHighlightColor: 'transparent',
        ...style,
      }}>
      {icon && <Sym name={icon} size={18} />}
      {children}
    </button>
  );
}

/* ── Timer visual: anillo que se vacía ────────────────────── */
function VisualTimer({ total, remaining, size = 240, stroke = 14, label, paused }) {
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const frac = total > 0 ? Math.max(0, Math.min(1, remaining / total)) : 0;
  const offset = circ * (1 - frac);
  const low = total > 0 && remaining <= Math.min(15, total * 0.15);
  const arcColor = low ? 'var(--md-tertiary)' : 'var(--md-primary)';
  return (
    <div style={{ position: 'relative', width: size, height: size }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)' }}>
        <circle cx={size / 2} cy={size / 2} r={r} fill="none"
          stroke="var(--md-surface-container-highest)" strokeWidth={stroke} />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none"
          stroke={arcColor} strokeWidth={stroke} strokeLinecap="round"
          strokeDasharray={circ} strokeDashoffset={offset}
          style={{ transition: 'stroke-dashoffset 1s linear, stroke .4s ease' }} />
      </svg>
      <div style={{
        position: 'absolute', inset: 0, display: 'flex', flexDirection: 'column',
        alignItems: 'center', justifyContent: 'center', gap: 2,
      }}>
        <div style={{
          fontFamily: 'var(--md-font)', fontWeight: 500,
          fontSize: size * 0.26, lineHeight: 1, letterSpacing: -1,
          color: 'var(--md-on-surface)', fontVariantNumeric: 'tabular-nums',
        }}>{fmtTimer(remaining)}</div>
        {label && (
          <div className="t-label-l" style={{
            color: 'var(--md-on-surface-variant)', textTransform: 'none',
            display: 'flex', alignItems: 'center', gap: 4,
          }}>
            {paused && <Sym name="pause" size={16} />}
            {paused ? 'En pausa' : label}
          </div>
        )}
      </div>
    </div>
  );
}

/* ── Indicador de progreso segmentado ─────────────────────── */
function StepProgress({ current, total, showLabel = true, compact = false }) {
  return (
    <div style={{ width: '100%' }}>
      <div style={{ display: 'flex', gap: 4 }}>
        {Array.from({ length: total }).map((_, i) => (
          <div key={i} style={{
            flex: 1, height: compact ? 4 : 6, borderRadius: 'var(--md-r-full)',
            background: i < current ? 'var(--md-primary)'
              : i === current ? 'var(--md-primary)'
              : 'var(--md-surface-container-highest)',
            opacity: i === current ? 0.55 : 1,
            transition: 'background .3s ease, opacity .3s ease',
          }} />
        ))}
      </div>
      {showLabel && (
        <div className="t-label-l" style={{
          marginTop: 10, color: 'var(--md-on-surface-variant)',
        }}>Paso {Math.min(current + 1, total)} de {total}</div>
      )}
    </div>
  );
}

/* ── Placeholder de imagen con textura ────────────────────── */
function ImagePlaceholder({ caption, height = 140, radius = 'var(--md-r-md)', style = {} }) {
  return (
    <div style={{
      height, borderRadius: radius, overflow: 'hidden', position: 'relative',
      background: 'var(--md-surface-container-high)',
      backgroundImage: 'repeating-linear-gradient(45deg, rgba(132,219,154,.06) 0 12px, rgba(132,219,154,.0) 12px 24px)',
      border: '1px solid var(--md-outline-variant)',
      display: 'flex', alignItems: 'center', justifyContent: 'center',
      ...style,
    }}>
      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6, opacity: .8 }}>
        <Sym name="image" size={26} color="var(--md-on-surface-variant)" />
        <span style={{
          fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace',
          fontSize: 11, letterSpacing: .3, color: 'var(--md-on-surface-variant)',
        }}>{caption}</span>
      </div>
    </div>
  );
}

/* ── Chip de estado ───────────────────────────────────────── */
function StateChip({ state }) {
  const map = {
    active: { label: 'Activa ahora', bg: 'var(--md-primary-container)', fg: 'var(--md-on-primary-container)', dot: true },
    next: { label: 'Próxima', bg: 'var(--md-surface-container-highest)', fg: 'var(--md-on-surface-variant)' },
    done: { label: 'Hecha hoy', bg: 'transparent', fg: 'var(--md-on-surface-variant)', icon: 'check' },
    later: { label: 'Más tarde', bg: 'var(--md-surface-container-highest)', fg: 'var(--md-on-surface-variant)' },
  };
  const c = map[state] || map.later;
  return (
    <div style={{
      display: 'inline-flex', alignItems: 'center', gap: 6,
      padding: c.icon ? '5px 12px 5px 8px' : '6px 12px', borderRadius: 'var(--md-r-sm)',
      background: c.bg, color: c.fg,
      border: state === 'done' ? '1px solid var(--md-outline-variant)' : 'none',
      fontFamily: 'var(--md-font)', fontSize: 12, fontWeight: 500, letterSpacing: .4,
      whiteSpace: 'nowrap',
    }}>
      {c.dot && <LiveDot />}
      {c.icon && <Sym name={c.icon} size={16} />}
      {c.label}
    </div>
  );
}
function LiveDot() {
  return (
    <span style={{ position: 'relative', width: 8, height: 8, display: 'inline-block' }}>
      <span style={{
        position: 'absolute', inset: 0, borderRadius: '50%',
        background: 'var(--md-primary)', animation: 'caucePulse 2.4s ease-out infinite',
      }} />
      <span style={{ position: 'absolute', inset: 0, borderRadius: '50%', background: 'var(--md-primary)' }} />
    </span>
  );
}

/* ── Tarjeta de rutina ────────────────────────────────────── */
function RoutineCard({ routine, state = 'later', onClick, progressStep }) {
  const active = state === 'active';
  const done = state === 'done';
  return (
    <button onClick={onClick}
      onMouseDown={e => e.currentTarget.style.transform = 'scale(.99)'}
      onMouseUp={e => e.currentTarget.style.transform = 'scale(1)'}
      onMouseLeave={e => e.currentTarget.style.transform = 'scale(1)'}
      style={{
        width: '100%', textAlign: 'left', cursor: 'pointer', display: 'block',
        border: active ? '1px solid var(--md-primary)' : '1px solid var(--md-outline-variant)',
        background: active ? 'var(--md-surface-container-high)' : 'var(--md-surface-container-low)',
        borderRadius: 'var(--md-r-lg)', padding: 18, fontFamily: 'var(--md-font)',
        transition: 'transform .08s ease, background .2s ease',
        WebkitTapHighlightColor: 'transparent', opacity: done ? 0.72 : 1,
      }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
        <div style={{
          width: 48, height: 48, borderRadius: 'var(--md-r-md)', flexShrink: 0,
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          background: active ? 'var(--md-primary)' : 'var(--md-surface-container-highest)',
          color: active ? 'var(--md-on-primary)' : 'var(--md-on-surface-variant)',
        }}>
          <Sym name={done ? 'check' : routine.icon} size={26} fill={active} />
        </div>
        <div style={{ flex: 1, minWidth: 0 }}>
          <div className="t-title-m" style={{ color: 'var(--md-on-surface)' }}>{routine.name}</div>
          <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2 }}>
            {routine.count} pasos · {fmtDur(routine.totalMin)}
          </div>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 8, flexShrink: 0 }}>
          <div className="t-title-m" style={{ color: active ? 'var(--md-primary)' : 'var(--md-on-surface)', fontVariantNumeric: 'tabular-nums' }}>
            {routine.start}
          </div>
          <StateChip state={state} />
        </div>
      </div>
      {active && progressStep != null && (
        <div style={{ marginTop: 16 }}>
          <StepProgress current={progressStep} total={routine.count} showLabel={false} compact />
          <div className="t-label-l" style={{ marginTop: 8, color: 'var(--md-on-surface-variant)' }}>
            Paso {Math.min(progressStep + 1, routine.count)} de {routine.count} · {routine.steps[Math.min(progressStep, routine.count - 1)].t}
          </div>
        </div>
      )}
    </button>
  );
}

/* ── Tarjeta de paso ──────────────────────────────────────── */
function StepCard({ step, index, status = 'pending' }) {
  const done = status === 'done';
  const current = status === 'current';
  return (
    <div style={{
      display: 'flex', gap: 14, padding: 16, fontFamily: 'var(--md-font)',
      borderRadius: 'var(--md-r-md)',
      background: current ? 'var(--md-surface-container-high)' : 'transparent',
      border: current ? '1px solid var(--md-outline-variant)' : '1px solid transparent',
      opacity: done ? 0.6 : 1, alignItems: 'flex-start',
    }}>
      <div style={{
        width: 34, height: 34, borderRadius: '50%', flexShrink: 0, marginTop: 2,
        display: 'flex', alignItems: 'center', justifyContent: 'center',
        background: done ? 'var(--md-primary)' : current ? 'var(--md-primary-container)' : 'var(--md-surface-container-highest)',
        color: done ? 'var(--md-on-primary)' : current ? 'var(--md-on-primary-container)' : 'var(--md-on-surface-variant)',
        fontSize: 14, fontWeight: 600,
      }}>
        {done ? <Sym name="check" size={20} /> : index + 1}
      </div>
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Sym name={step.icon} size={20} color="var(--md-on-surface-variant)" />
          <span className="t-title-m" style={{
            color: 'var(--md-on-surface)', textDecoration: done ? 'line-through' : 'none',
          }}>{step.t}</span>
          {step.opt && (
            <span className="t-label-s" style={{
              padding: '2px 8px', borderRadius: 'var(--md-r-xs)', textTransform: 'uppercase',
              background: 'var(--md-surface-container-highest)', color: 'var(--md-on-surface-variant)',
            }}>opcional</span>
          )}
        </div>
        <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 4 }}>
          {step.m > 0 ? (step.sub || `${step.m} min`) : 'Fin de la rutina'}
        </div>
        {step.img && (
          <ImagePlaceholder caption={step.img} height={120} style={{ marginTop: 12 }} />
        )}
      </div>
    </div>
  );
}

/* ── Top App Bar M3 (small) ───────────────────────────────── */
function TopBar({ title, onBack, actions = [], align = 'left', transparent }) {
  return (
    <div style={{
      display: 'flex', alignItems: 'center', gap: 4, height: 64, padding: '0 4px',
      background: transparent ? 'transparent' : 'var(--md-surface)', flexShrink: 0,
    }}>
      {onBack ? (
        <IconButton icon="arrow_back" onClick={onBack} />
      ) : <div style={{ width: align === 'center' ? 48 : 12 }} />}
      <div className="t-title-l" style={{
        flex: 1, color: 'var(--md-on-surface)',
        textAlign: align === 'center' ? 'center' : 'left',
        paddingLeft: align === 'center' ? 0 : (onBack ? 4 : 8),
      }}>{title}</div>
      {actions.map((a, i) => <IconButton key={i} icon={a.icon} onClick={a.onClick} />)}
      {align === 'center' && actions.length === 0 && <div style={{ width: 48 }} />}
    </div>
  );
}
function IconButton({ icon, onClick, color, fill, badge }) {
  return (
    <button onClick={onClick} style={{
      width: 48, height: 48, borderRadius: '50%', border: 'none', background: 'transparent',
      cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center',
      color: color || 'var(--md-on-surface-variant)', position: 'relative',
      WebkitTapHighlightColor: 'transparent', flexShrink: 0,
    }}>
      <Sym name={icon} size={24} fill={fill} />
      {badge && <span style={{
        position: 'absolute', top: 10, right: 10, width: 8, height: 8, borderRadius: '50%',
        background: 'var(--md-tertiary)', border: '2px solid var(--md-surface)',
      }} />}
    </button>
  );
}

/* ── Marco de dispositivo Android (dark) ──────────────────── */
function CauceFrame({ children, clock = '08:10', immersive = false }) {
  return (
    <div style={{
      width: 412, height: 892, borderRadius: 44, padding: 10,
      background: 'linear-gradient(150deg, #2a2d2a, #161816)',
      boxShadow: '0 40px 90px rgba(0,0,0,.55), inset 0 0 0 1px rgba(255,255,255,.04)',
      flexShrink: 0,
    }}>
      <div style={{
        width: '100%', height: '100%', borderRadius: 36, overflow: 'hidden',
        background: 'var(--md-surface)', display: 'flex', flexDirection: 'column',
        position: 'relative',
      }}>
        <StatusBar clock={clock} />
        <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          {children}
        </div>
        <GestureNav light={immersive} />
      </div>
    </div>
  );
}
function StatusBar({ clock }) {
  return (
    <div style={{
      height: 36, display: 'flex', alignItems: 'center', justifyContent: 'space-between',
      padding: '0 22px', flexShrink: 0, position: 'relative', zIndex: 5,
    }}>
      <span style={{
        fontFamily: 'var(--md-font)', fontSize: 14, fontWeight: 600, letterSpacing: .3,
        color: 'var(--md-on-surface)', fontVariantNumeric: 'tabular-nums',
      }}>{clock}</span>
      <div style={{
        position: 'absolute', left: '50%', top: 10, transform: 'translateX(-50%)',
        width: 12, height: 12, borderRadius: '50%', background: '#000',
      }} />
      <div style={{ display: 'flex', alignItems: 'center', gap: 7, color: 'var(--md-on-surface)' }}>
        <Sym name="signal_cellular_alt" size={16} fill />
        <Sym name="wifi" size={16} fill />
        <Sym name="battery_full" size={16} fill style={{ transform: 'rotate(90deg)' }} />
      </div>
    </div>
  );
}
function GestureNav({ light }) {
  return (
    <div style={{ height: 24, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
      <div style={{
        width: 130, height: 5, borderRadius: 3,
        background: light ? 'rgba(255,255,255,.5)' : 'var(--md-on-surface)', opacity: light ? 1 : .5,
      }} />
    </div>
  );
}

/* ── Scroll area helper ───────────────────────────────────── */
function Scroll({ children, style = {}, pad = 24 }) {
  return (
    <div className="cauce-scroll" style={{
      flex: 1, minHeight: 0, overflowY: 'auto', overflowX: 'hidden',
      padding: `0 ${pad}px ${pad}px`, ...style,
    }}>{children}</div>
  );
}

Object.assign(window, {
  Sym, BrandMark, FilledButton, TonalButton, OutlinedButton, TextButton,
  VisualTimer, StepProgress, ImagePlaceholder, StateChip, LiveDot,
  RoutineCard, StepCard, TopBar, IconButton, CauceFrame, StatusBar, GestureNav, Scroll,
});
