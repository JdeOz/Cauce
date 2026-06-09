/* global React, Sym, BrandMark, FilledButton, TonalButton, OutlinedButton, TextButton,
   VisualTimer, StepProgress, ImagePlaceholder, StateChip, RoutineCard, StepCard,
   TopBar, IconButton, Scroll, ROUTINES, fmtDur, fmtClock, fmtTimer, contextAt */
const { useState: useStateN, useEffect: useEffectN } = React;

/* ════ Pantalla 1 — AHORA ════════════════════════════════════ */
function NowScreen({ simMin, run, actions, nav }) {
  if (run) return <NowActive run={run} actions={actions} nav={nav} />;
  return <NowFree simMin={simMin} nav={nav} actions={actions} />;
}

/* ── Estado A: rutina activa ──────────────────────────────── */
function NowActive({ run, actions, nav }) {
  const r = ROUTINES[run.idx];
  const step = r.steps[run.step];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar
        title="Cauce"
        align="left"
        actions={[
          { icon: 'calendar_view_day', onClick: () => nav.push('day') },
          { icon: 'format_list_bulleted', onClick: () => nav.push('routines') },
        ]}
      />
      <Scroll style={{ display: 'flex', flexDirection: 'column' }}>
        {/* chip rutina activa */}
        <div style={{ display: 'flex', justifyContent: 'center', marginTop: 4, marginBottom: 22 }}>
          <div style={{
            display: 'inline-flex', alignItems: 'center', gap: 10, padding: '8px 16px 8px 8px',
            borderRadius: 'var(--md-r-full)', background: 'var(--md-surface-container-high)',
          }}>
            <div style={{
              width: 28, height: 28, borderRadius: '50%', background: 'var(--md-primary)',
              display: 'flex', alignItems: 'center', justifyContent: 'center',
            }}>
              <Sym name={r.icon} size={18} fill color="var(--md-on-primary)" />
            </div>
            <span className="t-title-s" style={{ color: 'var(--md-on-surface)' }}>{r.name}</span>
          </div>
        </div>

        {/* paso actual */}
        <div style={{ textAlign: 'center', marginBottom: 6 }}>
          <div className="t-label-l" style={{ color: 'var(--md-on-surface-variant)', marginBottom: 8 }}>
            AHORA TOCA
          </div>
          <div className="t-headline-m" style={{ color: 'var(--md-on-surface)', textWrap: 'balance', padding: '0 8px' }}>
            {step.t}
          </div>
        </div>

        {/* timer */}
        <div style={{ display: 'flex', justifyContent: 'center', margin: '22px 0 24px' }}>
          <VisualTimer total={run.total} remaining={run.remaining} size={216} paused={run.paused}
            label={step.sub || `${step.m} min`} />
        </div>

        {/* progreso */}
        <StepProgress current={run.step} total={r.count} />

        <div style={{ flex: 1 }} />

        {/* acciones */}
        <div style={{ marginTop: 26 }}>
          <FilledButton large icon="check" onClick={actions.advance}>Ya lo hice</FilledButton>
          <div style={{ display: 'flex', gap: 8, marginTop: 10 }}>
            <TextButton icon="snooze" onClick={actions.postpone} style={{ flex: 1 }}>Posponer</TextButton>
            <TextButton icon="skip_next" onClick={actions.skip} style={{ flex: 1 }}
              color="var(--md-on-surface-variant)">Saltar paso</TextButton>
          </div>
          <div style={{ display: 'flex', justifyContent: 'center', marginTop: 4 }}>
            <TextButton icon="open_in_full" onClick={() => nav.push('running')}
              color="var(--md-on-surface-variant)">Abrir en pantalla completa</TextButton>
          </div>
        </div>
      </Scroll>
    </div>
  );
}

/* ── Estado B: tiempo libre ───────────────────────────────── */
function NowFree({ simMin, nav, actions }) {
  const { nextIdx } = contextAt(simMin);
  const upcoming = ROUTINES.filter(r => r.startMin > simMin);
  const next = upcoming[0];
  const later = upcoming.slice(1, 3);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar
        title="Cauce"
        align="left"
        actions={[
          { icon: 'calendar_view_day', onClick: () => nav.push('day') },
          { icon: 'format_list_bulleted', onClick: () => nav.push('routines') },
        ]}
      />
      <Scroll style={{ display: 'flex', flexDirection: 'column' }}>
        {/* hero tiempo libre */}
        <div style={{
          marginTop: 8, padding: '32px 24px', borderRadius: 'var(--md-r-xl)',
          background: 'var(--md-surface-container-low)', textAlign: 'center',
        }}>
          <div style={{
            width: 64, height: 64, borderRadius: '50%', margin: '0 auto 18px',
            background: 'var(--md-surface-container-high)',
            display: 'flex', alignItems: 'center', justifyContent: 'center',
          }}>
            <Sym name="self_improvement" size={34} color="var(--md-tertiary)" />
          </div>
          <div className="t-headline-m" style={{ color: 'var(--md-on-surface)' }}>Tiempo libre</div>
          <div className="t-body-l" style={{ color: 'var(--md-on-surface-variant)', marginTop: 8, textWrap: 'pretty' }}>
            No hay nada en curso. Es tuyo.
          </div>
        </div>

        {next ? (
          <>
            <div className="t-title-s" style={{ color: 'var(--md-on-surface-variant)', margin: '28px 4px 12px' }}>
              PRÓXIMA RUTINA
            </div>
            <NextRoutineCard routine={next} simMin={simMin} onClick={() => nav.push('detail', { idx: ROUTINES.indexOf(next) })} />

            {later.length > 0 && (
              <>
                <div className="t-title-s" style={{ color: 'var(--md-on-surface-variant)', margin: '24px 4px 12px' }}>
                  MÁS TARDE HOY
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {later.map(r => (
                    <RoutineCard key={r.id} routine={r} state="later"
                      onClick={() => nav.push('detail', { idx: ROUTINES.indexOf(r) })} />
                  ))}
                </div>
              </>
            )}
          </>
        ) : (
          <div style={{ marginTop: 28, padding: '28px 24px', textAlign: 'center' }}>
            <Sym name="bedtime" size={32} color="var(--md-on-surface-variant)" />
            <div className="t-title-m" style={{ color: 'var(--md-on-surface)', marginTop: 12 }}>
              Ya terminaste por hoy
            </div>
            <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 4 }}>
              Descansa. Mañana seguimos.
            </div>
          </div>
        )}

        <div style={{ flex: 1, minHeight: 24 }} />

        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <OutlinedButton icon="format_list_bulleted" onClick={() => nav.push('routines')}>
            Ver todas las rutinas
          </OutlinedButton>
          <TextButton icon="calendar_view_day" onClick={() => nav.push('day')}
            style={{ alignSelf: 'center' }}>Ver día completo</TextButton>
        </div>
      </Scroll>
    </div>
  );
}

function NextRoutineCard({ routine, simMin, onClick }) {
  const diff = routine.startMin - simMin;
  return (
    <button onClick={onClick} style={{
      width: '100%', textAlign: 'left', cursor: 'pointer', display: 'block',
      border: '1px solid var(--md-outline-variant)', background: 'var(--md-surface-container)',
      borderRadius: 'var(--md-r-lg)', padding: 20, fontFamily: 'var(--md-font)',
      WebkitTapHighlightColor: 'transparent',
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <div style={{
          width: 56, height: 56, borderRadius: 'var(--md-r-md)', flexShrink: 0,
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          background: 'var(--md-primary-container)', color: 'var(--md-on-primary-container)',
        }}>
          <Sym name={routine.icon} size={30} />
        </div>
        <div style={{ flex: 1, minWidth: 0 }}>
          <div className="t-title-l" style={{ color: 'var(--md-on-surface)' }}>{routine.name}</div>
          <div className="t-body-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 3 }}>
            {routine.count} pasos · {fmtDur(routine.totalMin)}
          </div>
        </div>
      </div>
      <div style={{
        display: 'flex', alignItems: 'center', gap: 8, marginTop: 16, paddingTop: 16,
        borderTop: '1px solid var(--md-outline-variant)',
      }}>
        <Sym name="schedule" size={18} color="var(--md-primary)" />
        <span className="t-title-m" style={{ color: 'var(--md-primary)' }}>{routine.start}</span>
        <span className="t-body-m" style={{ color: 'var(--md-on-surface-variant)' }}>· empieza en {fmtDur(diff)}</span>
      </div>
    </button>
  );
}

/* ════ Pantalla 2 — RUTINA EN EJECUCIÓN (inmersiva) ═════════ */
function RunningScreen({ run, actions, nav }) {
  const [showPostpone, setShowPostpone] = useStateN(false);
  const r = ROUTINES[run.idx];
  const step = r.steps[run.step];
  return (
    <div style={{
      display: 'flex', flexDirection: 'column', height: '100%',
      background: 'var(--md-surface-container-lowest)',
    }}>
      {/* cabecera mínima */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 4, padding: '8px 8px 0' }}>
        <IconButton icon="expand_more" onClick={() => nav.replace('now')} />
        <div style={{ flex: 1, textAlign: 'center' }}>
          <div className="t-title-s" style={{ color: 'var(--md-on-surface)' }}>{r.name}</div>
          <div className="t-label-m" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2 }}>
            Paso {run.step + 1} de {r.count}
          </div>
        </div>
        <div style={{ width: 48 }} />
      </div>

      <div style={{ padding: '0 24px', marginTop: 8 }}>
        <StepProgress current={run.step} total={r.count} showLabel={false} />
      </div>

      <Scroll style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', textAlign: 'center' }}>
        <div style={{ flex: 1 }} />
        <div style={{
          width: 72, height: 72, borderRadius: 'var(--md-r-lg)', marginBottom: 22,
          background: 'var(--md-primary-container)', color: 'var(--md-on-primary-container)',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
        }}>
          <Sym name={step.icon} size={40} />
        </div>
        <div className="t-headline-l" style={{ color: 'var(--md-on-surface)', textWrap: 'balance', marginBottom: 4 }}>
          {step.t}
        </div>
        {step.opt && (
          <div className="t-label-m" style={{ color: 'var(--md-on-surface-variant)', marginBottom: 4 }}>
            PASO OPCIONAL
          </div>
        )}

        {step.img && (
          <div style={{ width: '100%', maxWidth: 300, margin: '18px 0 4px' }}>
            <ImagePlaceholder caption={step.img} height={150} />
          </div>
        )}

        <div style={{ margin: '28px 0 8px' }}>
          <VisualTimer total={run.total} remaining={run.remaining} size={244} paused={run.paused}
            label={step.sub || `${step.m} min`} />
        </div>

        <TextButton icon={run.paused ? 'play_arrow' : 'pause'} onClick={actions.togglePause}
          color="var(--md-on-surface-variant)">
          {run.paused ? 'Reanudar' : 'Pausar'}
        </TextButton>

        <div style={{ flex: 1 }} />
      </Scroll>

      {/* acciones inferiores */}
      <div style={{ padding: 24, paddingTop: 8 }}>
        {showPostpone && (
          <div style={{ display: 'flex', gap: 8, marginBottom: 12, justifyContent: 'center' }}>
            <TonalButton onClick={() => { actions.addTime(5); setShowPostpone(false); }} style={{ width: 'auto', flex: 1 }}>+5 min</TonalButton>
            <TonalButton onClick={() => { actions.addTime(10); setShowPostpone(false); }} style={{ width: 'auto', flex: 1 }}>+10 min</TonalButton>
            <TonalButton onClick={() => { actions.postpone(); setShowPostpone(false); }} style={{ width: 'auto', flex: 1 }}>Más tarde</TonalButton>
          </div>
        )}
        <FilledButton large icon="check" onClick={actions.advance}>Ya lo hice</FilledButton>
        <div style={{ display: 'flex', gap: 8, marginTop: 10 }}>
          <TextButton icon="snooze" onClick={() => setShowPostpone(v => !v)} style={{ flex: 1 }}>Posponer</TextButton>
          <TextButton icon="skip_next" onClick={actions.skip} style={{ flex: 1 }}
            color="var(--md-on-surface-variant)">Saltar paso</TextButton>
        </div>
      </div>
    </div>
  );
}

/* ════ Rutina completada ════════════════════════════════════ */
function CompletedScreen({ run, nav }) {
  const r = ROUTINES[run.idx];
  return (
    <div style={{
      display: 'flex', flexDirection: 'column', height: '100%', textAlign: 'center',
      padding: 24, alignItems: 'center', justifyContent: 'center',
    }}>
      <div style={{ flex: 1 }} />
      <div className="cauce-pop" style={{
        width: 104, height: 104, borderRadius: '50%', marginBottom: 28,
        background: 'var(--md-primary)', color: 'var(--md-on-primary)',
        display: 'flex', alignItems: 'center', justifyContent: 'center',
      }}>
        <Sym name="check" size={58} weight={500} />
      </div>
      <div className="t-headline-l" style={{ color: 'var(--md-on-surface)' }}>Rutina completada</div>
      <div className="t-title-m" style={{ color: 'var(--md-primary)', marginTop: 8 }}>{r.name}</div>
      <div className="t-body-l" style={{ color: 'var(--md-on-surface-variant)', marginTop: 16, maxWidth: 280, textWrap: 'pretty' }}>
        Bien hecho. Sin presión para lo que sigue — descansa lo que necesites.
      </div>
      <div style={{
        display: 'flex', gap: 24, marginTop: 28, padding: '16px 24px',
        borderRadius: 'var(--md-r-lg)', background: 'var(--md-surface-container-low)',
      }}>
        <Summ n={`${r.count}`} l="pasos" />
        <div style={{ width: 1, background: 'var(--md-outline-variant)' }} />
        <Summ n={fmtDur(r.totalMin)} l="de rutina" />
      </div>
      <div style={{ flex: 1 }} />
      <FilledButton large icon="home" onClick={() => nav.replace('now')}>Volver a Ahora</FilledButton>
    </div>
  );
}
function Summ({ n, l }) {
  return (
    <div>
      <div className="t-title-l" style={{ color: 'var(--md-on-surface)' }}>{n}</div>
      <div className="t-body-s" style={{ color: 'var(--md-on-surface-variant)', marginTop: 2 }}>{l}</div>
    </div>
  );
}

Object.assign(window, { NowScreen, RunningScreen, CompletedScreen });
