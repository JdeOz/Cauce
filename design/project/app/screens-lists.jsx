/* global React, Sym, RoutineCard, StepCard, TopBar, Scroll, ImagePlaceholder,
   ROUTINES, fmtDur, fmtClock, contextAt */

/* helper: estado de una rutina según hora simulada */
function routineState(r, simMin) {
  if (simMin >= r.endMin) return 'done';
  if (simMin >= r.startMin && simMin < r.endMin) return 'active';
  const next = ROUTINES.find(x => x.startMin > simMin);
  if (next && next.id === r.id) return 'next';
  return 'later';
}

/* ════ Pantalla 3 — LISTA DE RUTINAS ════════════════════════ */
function RoutinesScreen({ simMin, nav }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar title="Mis rutinas" onBack={() => nav.pop()} />
      <Scroll style={{ paddingTop: 4 }}>
        <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', margin: '0 4px 18px' }}>
          5 rutinas, en orden a lo largo del día.
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {ROUTINES.map((r, i) => (
            <RoutineCard key={r.id} routine={r} state={routineState(r, simMin)}
              onClick={() => nav.push('detail', { idx: i })} />
          ))}
        </div>
      </Scroll>
    </div>
  );
}

/* ════ Pantalla 4 — DETALLE DE RUTINA ═══════════════════════ */
function DetailScreen({ idx, nav }) {
  const r = ROUTINES[idx];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar title={r.name} onBack={() => nav.pop()} />
      <Scroll style={{ paddingTop: 4 }}>
        {/* datos generales */}
        <div style={{
          display: 'flex', gap: 8, padding: '18px 4px 20px',
        }}>
          <InfoStat icon="schedule" value={r.start} label="inicio" />
          <InfoStat icon="timer" value={fmtDur(r.totalMin)} label="duración" />
          <InfoStat icon="checklist" value={`${r.count}`} label="pasos" />
        </div>

        <div className="t-title-s" style={{ color: 'var(--md-on-surface-variant)', margin: '0 4px 6px' }}>
          PASOS
        </div>
        <div style={{
          background: 'var(--md-surface-container-low)', borderRadius: 'var(--md-r-lg)',
          padding: 6, display: 'flex', flexDirection: 'column',
        }}>
          {r.steps.map((s, i) => (
            <React.Fragment key={i}>
              <StepCard step={s} index={i} status="pending" />
              {i < r.steps.length - 1 && (
                <div style={{ height: 1, background: 'var(--md-outline-variant)', margin: '0 16px', opacity: .5 }} />
              )}
            </React.Fragment>
          ))}
        </div>
        <div className="t-body-s" style={{
          color: 'var(--md-on-surface-variant)', textAlign: 'center', margin: '18px 0 4px',
        }}>
          Esta vista es solo informativa.
        </div>
      </Scroll>
    </div>
  );
}
function InfoStat({ icon, value, label }) {
  return (
    <div style={{
      flex: 1, padding: '16px 12px', borderRadius: 'var(--md-r-md)',
      background: 'var(--md-surface-container-low)', textAlign: 'center',
    }}>
      <Sym name={icon} size={22} color="var(--md-tertiary)" />
      <div className="t-title-m" style={{ color: 'var(--md-on-surface)', marginTop: 8, fontVariantNumeric: 'tabular-nums' }}>{value}</div>
      <div className="t-body-s" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2 }}>{label}</div>
    </div>
  );
}

/* ════ Pantalla 5 — DÍA COMPLETO (timeline vertical) ════════ */
function DayScreen({ simMin, nav }) {
  // construir secuencia: rutina, hueco libre, rutina...
  const seq = [];
  ROUTINES.forEach((r, i) => {
    seq.push({ kind: 'routine', r, idx: i });
    const next = ROUTINES[i + 1];
    if (next) {
      const gap = next.startMin - r.endMin;
      if (gap > 0) seq.push({ kind: 'free', from: r.endMin, to: next.startMin, mins: gap });
    }
  });

  const activeIdx = ROUTINES.findIndex(r => simMin >= r.startMin && simMin < r.endMin);
  const nextRoutine = ROUTINES.find(r => r.startMin > simMin);
  // índice en seq donde insertar el marcador "ahora"
  let nowAt = -1;
  if (activeIdx >= 0) nowAt = seq.findIndex(it => it.kind === 'routine' && it.idx === activeIdx);
  else if (nextRoutine) nowAt = seq.findIndex(it => it.kind === 'routine' && it.r.id === nextRoutine.id);
  else nowAt = seq.length;

  const rows = [];
  seq.forEach((it, i) => {
    if (i === nowAt) rows.push(<NowMarker key="now" simMin={simMin} />);
    rows.push(<TimelineRow key={i} item={it} simMin={simMin} nav={nav} />);
  });
  if (nowAt === seq.length) rows.push(<NowMarker key="now" simMin={simMin} ended />);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar title="Día completo" onBack={() => nav.pop()} />
      <Scroll style={{ paddingTop: 8, paddingLeft: 20, paddingRight: 20 }}>
        {rows}
      </Scroll>
    </div>
  );
}

function NowMarker({ simMin, ended }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, margin: '6px 0', position: 'relative' }}>
      <div style={{ width: 52, flexShrink: 0 }} />
      <div style={{
        display: 'inline-flex', alignItems: 'center', gap: 6, padding: '4px 12px 4px 10px',
        borderRadius: 'var(--md-r-full)', background: 'var(--md-primary)', color: 'var(--md-on-primary)',
        flexShrink: 0,
      }}>
        <span style={{ width: 6, height: 6, borderRadius: '50%', background: 'var(--md-on-primary)' }} />
        <span className="t-label-m" style={{ textTransform: 'none' }}>
          Ahora · {fmtClock(simMin)}
        </span>
      </div>
      <div style={{ flex: 1, height: 2, borderRadius: 2, background: 'var(--md-primary)', opacity: .5 }} />
    </div>
  );
}

function TimelineRow({ item, simMin, nav }) {
  if (item.kind === 'free') {
    return (
      <div style={{ display: 'flex', gap: 10, minHeight: 56 }}>
        <div style={{ width: 52, flexShrink: 0 }} />
        <div style={{ position: 'relative', width: 12, display: 'flex', justifyContent: 'center' }}>
          <div style={{ width: 2, background: 'var(--md-outline-variant)', flex: 1 }} />
        </div>
        <div style={{ flex: 1, padding: '10px 0 10px 8px', display: 'flex', alignItems: 'center', gap: 8 }}>
          <Sym name="more_vert" size={18} color="var(--md-on-surface-variant)" style={{ opacity: .5 }} />
          <span className="t-body-m" style={{ color: 'var(--md-on-surface-variant)' }}>
            Tiempo libre · {fmtDur(item.mins)}
          </span>
        </div>
      </div>
    );
  }
  // routine
  const r = item.r;
  const state = routineState(r, simMin);
  const active = state === 'active';
  const done = state === 'done';
  const accent = active ? 'var(--md-primary)' : done ? 'var(--md-outline)' : 'var(--md-tertiary)';
  return (
    <div style={{ display: 'flex', gap: 10, alignItems: 'stretch' }}>
      {/* hora */}
      <div style={{ width: 52, flexShrink: 0, paddingTop: 14, textAlign: 'right' }}>
        <span className="t-label-l" style={{
          color: active ? 'var(--md-primary)' : 'var(--md-on-surface-variant)',
          fontVariantNumeric: 'tabular-nums',
        }}>{r.start}</span>
      </div>
      {/* rail */}
      <div style={{ position: 'relative', width: 12, display: 'flex', justifyContent: 'center' }}>
        <div style={{ width: 2, background: 'var(--md-outline-variant)', position: 'absolute', top: 0, bottom: 0 }} />
        <div style={{
          width: 14, height: 14, borderRadius: '50%', marginTop: 16, zIndex: 1,
          background: active ? 'var(--md-primary)' : 'var(--md-surface)',
          border: `3px solid ${accent}`,
        }} />
      </div>
      {/* card */}
      <div style={{ flex: 1, padding: '6px 0 14px' }}>
        <button onClick={() => nav.push('detail', { idx: item.idx })} style={{
          width: '100%', textAlign: 'left', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 12,
          border: active ? '1px solid var(--md-primary)' : '1px solid var(--md-outline-variant)',
          background: active ? 'var(--md-surface-container-high)' : 'var(--md-surface-container-low)',
          borderRadius: 'var(--md-r-md)', padding: 14, fontFamily: 'var(--md-font)',
          opacity: done ? 0.6 : 1, WebkitTapHighlightColor: 'transparent',
        }}>
          <div style={{
            width: 40, height: 40, borderRadius: 'var(--md-r-sm)', flexShrink: 0,
            display: 'flex', alignItems: 'center', justifyContent: 'center',
            background: active ? 'var(--md-primary)' : 'var(--md-surface-container-highest)',
            color: active ? 'var(--md-on-primary)' : 'var(--md-on-surface-variant)',
          }}>
            <Sym name={done ? 'check' : r.icon} size={22} fill={active} />
          </div>
          <div style={{ flex: 1, minWidth: 0 }}>
            <div className="t-title-s" style={{ color: 'var(--md-on-surface)' }}>{r.name}</div>
            <div className="t-body-s" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2 }}>
              {r.count} pasos · {fmtDur(r.totalMin)}
            </div>
          </div>
          {active && (
            <span className="t-label-s" style={{
              padding: '4px 8px', borderRadius: 'var(--md-r-xs)', textTransform: 'none',
              background: 'var(--md-primary-container)', color: 'var(--md-on-primary-container)',
            }}>Activa</span>
          )}
        </button>
      </div>
    </div>
  );
}

Object.assign(window, { RoutinesScreen, DetailScreen, DayScreen, routineState });
