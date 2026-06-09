/* global React, ReactDOM, ROUTINES, fmtClock, fmtDur, contextAt,
   CauceFrame, Onboarding, NowScreen, RunningScreen, CompletedScreen,
   RoutinesScreen, DetailScreen, DayScreen, Sym, BrandMark */
const { useState, useEffect, useRef } = React;

const DEFAULT_MIN = 8 * 60 + 12; // 08:12 — rutina matutina activa

function makeRun(idx, simMin) {
  const r = ROUTINES[idx];
  const el = simMin - r.startMin;
  if (el < 0 || el >= r.totalMin) return null;
  let acc = 0, cur = 0, into = 0;
  for (let i = 0; i < r.steps.length; i++) {
    const m = r.steps[i].m;
    if (el < acc + m || i === r.steps.length - 1) { cur = i; into = el - acc; break; }
    acc += m;
  }
  const total = r.steps[cur].m * 60;
  const remaining = total > 0 ? Math.max(0, total - Math.round(into * 60)) : 0;
  return { idx, step: cur, total, remaining, paused: false };
}

function App() {
  const [onboarded, setOnboarded] = useState(true);
  const [simMin, setSimMin] = useState(DEFAULT_MIN);
  const [run, setRun] = useState(() => makeRun(0, DEFAULT_MIN));
  const [stack, setStack] = useState([{ screen: 'now' }]);
  const [toast, setToast] = useState(null);
  const toastT = useRef(null);

  const top = stack[stack.length - 1];

  const nav = {
    push: (screen, params) => setStack(s => [...s, { screen, params }]),
    pop: () => setStack(s => (s.length > 1 ? s.slice(0, -1) : s)),
    replace: (screen, params) => setStack(s => [...s.slice(0, -1), { screen, params }]),
    reset: arr => setStack(arr),
  };

  function showToast(msg) {
    setToast(msg);
    clearTimeout(toastT.current);
    toastT.current = setTimeout(() => setToast(null), 2600);
  }

  // tick del timer
  useEffect(() => {
    if (!run || run.paused || run.remaining <= 0) return;
    const id = setInterval(() => {
      setRun(r => (r && !r.paused && r.remaining > 0 ? { ...r, remaining: r.remaining - 1 } : r));
    }, 1000);
    return () => clearInterval(id);
  }, [run]);

  const actions = {
    advance: () => {
      if (!run) return;
      const r = ROUTINES[run.idx];
      const ns = run.step + 1;
      if (ns >= r.count) { setStack(s => [...s, { screen: 'completed' }]); return; }
      const st = r.steps[ns];
      setRun({ ...run, step: ns, total: st.m * 60, remaining: st.m * 60, paused: false });
    },
    skip: () => { actions.advance(); },
    postpone: () => {
      setRun(null);
      showToast('Pospuesta. La retomamos más tarde, sin problema.');
      nav.reset([{ screen: 'now' }]);
    },
    addTime: min => setRun(r => (r ? { ...r, total: r.total + min * 60, remaining: r.remaining + min * 60 } : r)),
    togglePause: () => setRun(r => (r ? { ...r, paused: !r.paused } : r)),
  };

  // ── controles de demo ──────────────────────────────────────
  function startFresh(idx) {
    const r = ROUTINES[idx];
    setSimMin(r.startMin);
    setRun({ idx, step: 0, total: r.steps[0].m * 60, remaining: r.steps[0].m * 60, paused: false });
    setOnboarded(true);
    setStack([{ screen: 'now' }, { screen: 'running' }]);
  }
  const demo = {
    onboarding: () => { setOnboarded(false); },
    nowActive: () => { setOnboarded(true); setSimMin(DEFAULT_MIN); setRun(makeRun(0, DEFAULT_MIN)); nav.reset([{ screen: 'now' }]); },
    nowFree: () => { setOnboarded(true); setSimMin(10 * 60 + 30); setRun(null); nav.reset([{ screen: 'now' }]); },
    running: () => startFresh(0),
    routines: () => { setOnboarded(true); nav.reset([{ screen: 'now' }, { screen: 'routines' }]); },
    detail: () => { setOnboarded(true); nav.reset([{ screen: 'now' }, { screen: 'routines' }, { screen: 'detail', params: { idx: 2 } }]); },
    day: () => { setOnboarded(true); nav.reset([{ screen: 'now' }, { screen: 'day' }]); },
    completed: () => { setOnboarded(true); setRun({ idx: 0, step: 11, total: 0, remaining: 0, paused: false }); nav.reset([{ screen: 'now' }, { screen: 'completed' }]); },
  };

  // ── render de la pantalla activa ───────────────────────────
  let screen, immersive = false;
  if (!onboarded) {
    screen = <Onboarding onFinish={demo.nowActive} />;
  } else {
    switch (top.screen) {
      case 'now': screen = <NowScreen simMin={simMin} run={run} actions={actions} nav={nav} />; break;
      case 'running': screen = <RunningScreen run={run || makeRun(0, simMin) || { idx: 0, step: 0, total: 120, remaining: 120, paused: false }} actions={actions} nav={nav} />; immersive = true; break;
      case 'completed': screen = <CompletedScreen run={run || { idx: 0 }} nav={nav} />; break;
      case 'routines': screen = <RoutinesScreen simMin={simMin} nav={nav} />; break;
      case 'detail': screen = <DetailScreen idx={top.params.idx} nav={nav} />; break;
      case 'day': screen = <DayScreen simMin={simMin} nav={nav} />; break;
      default: screen = <NowScreen simMin={simMin} run={run} actions={actions} nav={nav} />;
    }
  }

  const curScreenKey = onboarded ? top.screen + (top.params ? JSON.stringify(top.params) : '') : 'onboarding';

  return (
    <div className="stage">
      <PhonePane clock={fmtClock(simMin)} immersive={immersive} screen={screen} screenKey={curScreenKey} toast={toast} />
      <ControlPanel demo={demo} simMin={simMin} setSimMin={setSimMin} run={run} top={top} onboarded={onboarded} />
    </div>
  );
}

/* ── Teléfono escalado a viewport ──────────────────────────── */
function PhonePane({ clock, immersive, screen, screenKey, toast }) {
  const [scale, setScale] = useState(1);
  useEffect(() => {
    const fit = () => {
      const h = window.innerHeight - 48;
      const w = (window.innerWidth > 980 ? window.innerWidth - 420 : window.innerWidth) - 48;
      setScale(Math.max(0.45, Math.min(1, h / 912, w / 432)));
    };
    fit();
    window.addEventListener('resize', fit);
    return () => window.removeEventListener('resize', fit);
  }, []);
  return (
    <div className="phone-pane">
      <div style={{ width: 432 * scale, height: 912 * scale }}>
        <div style={{ transform: `scale(${scale})`, transformOrigin: 'top left' }}>
          <CauceFrame clock={clock} immersive={immersive}>
            <div key={screenKey} className="screen-anim" style={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
              {screen}
            </div>
            {toast && (
              <div className="cauce-toast" style={{
                position: 'absolute', left: 16, right: 16, bottom: 36, zIndex: 20,
                background: 'var(--md-inverse-surface)', color: 'var(--md-inverse-on-surface)',
                borderRadius: 'var(--md-r-sm)', padding: '14px 16px', boxShadow: 'var(--md-elev-3)',
                fontFamily: 'var(--md-font)', fontSize: 14, lineHeight: '20px',
              }}>{toast}</div>
            )}
          </CauceFrame>
        </div>
      </div>
    </div>
  );
}

/* ── Panel de control de la demo ───────────────────────────── */
function ControlPanel({ demo, simMin, setSimMin, run, top, onboarded }) {
  const cur = onboarded ? top.screen : 'onboarding';
  const items = [
    { k: 'onboarding', label: 'Onboarding (primera vez)', icon: 'auto_awesome', go: demo.onboarding, screens: ['onboarding'] },
    { k: 'now', label: 'Ahora — rutina activa', icon: 'play_circle', go: demo.nowActive },
    { k: 'free', label: 'Ahora — tiempo libre', icon: 'self_improvement', go: demo.nowFree },
    { k: 'running', label: 'Rutina en ejecución', icon: 'fullscreen', go: demo.running, screens: ['running'] },
    { k: 'completed', label: 'Rutina completada', icon: 'task_alt', go: demo.completed, screens: ['completed'] },
    { k: 'routines', label: 'Lista de rutinas', icon: 'format_list_bulleted', go: demo.routines, screens: ['routines'] },
    { k: 'detail', label: 'Detalle de rutina', icon: 'description', go: demo.detail, screens: ['detail'] },
    { k: 'day', label: 'Día completo', icon: 'calendar_view_day', go: demo.day, screens: ['day'] },
  ];
  const isActive = it => (it.screens ? it.screens.includes(cur) : (it.k === 'now' && cur === 'now' && run) || (it.k === 'free' && cur === 'now' && !run));
  return (
    <aside className="control-panel">
      <div className="cp-head">
        <BrandMark size={40} radius={12} />
        <div>
          <div className="cp-title">Cauce</div>
          <div className="cp-sub">Prototipo · Material 3 · Android</div>
        </div>
      </div>

      <div className="cp-section-label">Recorrido de la demo</div>
      <div className="cp-list">
        {items.map(it => (
          <button key={it.k} onClick={it.go} className={'cp-btn' + (isActive(it) ? ' active' : '')}>
            <span className="material-symbols-outlined" style={{ fontSize: 20 }}>{it.icon}</span>
            <span>{it.label}</span>
            {isActive(it) && <span className="material-symbols-outlined cp-check">check</span>}
          </button>
        ))}
      </div>

      <div className="cp-section-label" style={{ marginTop: 20 }}>Hora simulada · {fmtClock(simMin)}</div>
      <input type="range" min="0" max="1439" step="5" value={simMin}
        onChange={e => setSimMin(parseInt(e.target.value))} className="cp-slider" />
      <div className="cp-hint">Mueve la hora para ver cambiar “Ahora”, la próxima rutina y la línea del día.</div>

      <div className="cp-foot">
        <a href="Cauce - Sistema de diseño.html" className="cp-link">
          <span className="material-symbols-outlined" style={{ fontSize: 18 }}>palette</span>
          Ver sistema de diseño y componentes
        </a>
      </div>
    </aside>
  );
}

ReactDOM.createRoot(document.getElementById('root')).render(<App />);
