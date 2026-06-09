// Datos reales de las 5 rutinas — App "Cauce"
// Cada paso: { t: título, m: minutos estimados, icon: Material Symbol, img?: caption placeholder, opt?: opcional }

const ROUTINES = [
  {
    id: 'matutina',
    name: 'Rutina matutina',
    start: '08:00',
    startMin: 8 * 60,
    icon: 'wb_twilight',
    blurb: 'Arrancar el día con calma.',
    steps: [
      { t: 'Levantarme', m: 2, icon: 'sunny' },
      { t: 'Lavar cara', m: 2, icon: 'wash' },
      { t: 'Lavar dientes', m: 3, icon: 'dentistry' },
      { t: 'Desodorante', m: 1, icon: 'sanitizer' },
      { t: 'Bloqueador SPF 50', m: 2, icon: 'wb_sunny' },
      { t: 'Cambiarme', m: 4, icon: 'checkroom' },
      { t: 'Vaso de agua 500 ml', m: 2, icon: 'water_full' },
      { t: 'Paseo con el perro', m: 25, icon: 'pets', sub: '20–30 min' },
      { t: 'Comida y agua del perro', m: 3, icon: 'bowl' },
      { t: 'Mini-estiramientos posturales', m: 5, icon: 'self_improvement', sub: '5 min', img: 'estiramiento postural' },
      { t: 'Servir desayuno', m: 5, icon: 'brunch_dining' },
      { t: 'Comer desayuno', m: 6, icon: 'restaurant' },
    ],
  },
  {
    id: 'mediodia',
    name: 'Rutina mediodía',
    start: '13:00',
    startMin: 13 * 60,
    icon: 'light_mode',
    blurb: 'Pausa y recarga a media jornada.',
    steps: [
      { t: 'Pausar PC', m: 1, icon: 'pause_circle' },
      { t: 'Vaso de agua 500 ml', m: 2, icon: 'water_full' },
      { t: 'Servir / calentar almuerzo', m: 7, icon: 'microwave' },
      { t: 'Comer almuerzo', m: 20, icon: 'lunch_dining' },
    ],
  },
  {
    id: 'caminata',
    name: 'Rutina caminata',
    start: '17:30',
    startMin: 17 * 60 + 30,
    icon: 'directions_walk',
    blurb: 'Mover el cuerpo y despejar la mente.',
    steps: [
      { t: 'Ropa cómoda / zapatillas', m: 5, icon: 'checkroom' },
      { t: 'Sacar al perro a paseo corto', m: 13, icon: 'pets', sub: '10–15 min' },
      { t: 'Volver, agua para el perro', m: 2, icon: 'bowl' },
      { t: 'Audífonos y celular cargado', m: 3, icon: 'headphones' },
      { t: 'Vaso de agua 300 ml', m: 1, icon: 'water_full' },
      { t: 'Salir a caminar', m: 90, icon: 'directions_walk', sub: '1 h 30 min' },
      { t: 'Volver a casa', m: 5, icon: 'home' },
      { t: 'Vaso de agua 300 ml', m: 1, icon: 'water_full' },
      { t: 'Estiramientos de piernas', m: 5, icon: 'sports_gymnastics', sub: '5 min', img: 'estiramiento de piernas' },
      { t: 'Ducha tibia', m: 10, icon: 'shower', sub: '5–10 min' },
      { t: 'Ropa cómoda', m: 5, icon: 'checkroom' },
      { t: 'Desodorante', m: 1, icon: 'sanitizer' },
    ],
  },
  {
    id: 'cena',
    name: 'Rutina cena',
    start: '21:00',
    startMin: 21 * 60,
    icon: 'dinner_dining',
    blurb: 'Cerrar el día alimentado.',
    steps: [
      { t: 'Comida del perro', m: 3, icon: 'bowl' },
      { t: 'Vaso de agua 500 ml', m: 2, icon: 'water_full' },
      { t: 'Preparar cena', m: 10, icon: 'skillet' },
      { t: 'Comer cena', m: 15, icon: 'dinner_dining' },
    ],
  },
  {
    id: 'nocturna',
    name: 'Rutina nocturna',
    start: '23:30',
    startMin: 23 * 60 + 30,
    icon: 'bedtime',
    blurb: 'Bajar revoluciones para dormir.',
    steps: [
      { t: 'Paseo nocturno del perro', m: 10, icon: 'pets' },
      { t: 'Mini-estiramientos posturales', m: 5, icon: 'self_improvement', sub: '5 min', img: 'estiramiento postural' },
      { t: 'Hilo dental', m: 2, icon: 'dentistry' },
      { t: 'Lavar dientes', m: 3, icon: 'dentistry' },
      { t: 'Lavar cara', m: 2, icon: 'wash' },
      { t: 'Celular fuera del cuarto', m: 1, icon: 'mobile_off' },
      { t: 'Audiolibro o podcast', m: 10, icon: 'podcasts', sub: '10 min', opt: true },
      { t: 'Dormir', m: 0, icon: 'dark_mode' },
    ],
  },
];

// Totales derivados
ROUTINES.forEach(r => {
  r.totalMin = r.steps.reduce((s, st) => s + st.m, 0);
  r.count = r.steps.length;
  r.endMin = r.startMin + r.totalMin;
});

// Formatea minutos totales a "1 h 30 min" / "30 min"
function fmtDur(min) {
  if (min < 60) return `${min} min`;
  const h = Math.floor(min / 60);
  const m = min % 60;
  return m ? `${h} h ${m} min` : `${h} h`;
}

// Formatea minutos-desde-medianoche a "HH:MM" 24h
function fmtClock(totalMin) {
  const m = ((totalMin % 1440) + 1440) % 1440;
  const h = Math.floor(m / 60);
  const mm = m % 60;
  return `${String(h).padStart(2, '0')}:${String(mm).padStart(2, '0')}`;
}

// Formatea segundos a "M:SS"
function fmtTimer(sec) {
  const s = Math.max(0, Math.round(sec));
  const m = Math.floor(s / 60);
  const ss = s % 60;
  return `${m}:${String(ss).padStart(2, '0')}`;
}

// Dada la hora simulada (min), devuelve { activeIdx, nextIdx } según ventanas de rutina
function contextAt(simMin) {
  let activeIdx = -1;
  for (let i = 0; i < ROUTINES.length; i++) {
    const r = ROUTINES[i];
    if (simMin >= r.startMin && simMin < r.endMin) { activeIdx = i; break; }
  }
  let nextIdx = ROUTINES.findIndex(r => r.startMin > simMin);
  return { activeIdx, nextIdx };
}

Object.assign(window, { ROUTINES, fmtDur, fmtClock, fmtTimer, contextAt });
