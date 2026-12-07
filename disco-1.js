/* disco-1.js — el disco del año: la cuenta y el dibujo (HTML como texto), sin DOM ni red.
   Lo usa Casa de Puntos (pestaña 📅 → 🌀 Año) y está pensado para que Timón lo importe tal cual (ver DISCO.md).
   El anfitrión pone los datos (`entrada`), los textos traducidos y el CSS (`.dsc-*`); acá no hay idioma, ni base, ni estilos.
   Un cambio incompatible es un `disco-2.js`.

   entrada = {
     ini,                       // 'AAAA-MM-DD' del primer día del disco (ventanaAnio)
     n,                         // cantidad de días del disco (365 o 366)
     hoy, sel,                  // 'AAAA-MM-DD'
     info(iso)  → { tele: bool, elige: 'Yacko', peli: 'qué ven' | '', juego: bool, acts: [{ hora: 'HH:MM'|'', titulo, fuente: 'timon'|'aprobada'|'propuesta' }] },
     corto(iso) → 'lun'  (día de la semana abreviado, en el idioma del anfitrión),
     mesCorto(iso) → 'dic',  mesLargo(i0a11) → 'diciembre',
     libre: 'libre'            // texto de un día sin actividades
   }
   estado = { vd, sc }         // vd: día que está en el centro (0 = ini, con decimales); sc: zoom (1 = el disco entero) */

export const VERSION = 'disco-1.1';
export const ZOOM_DISCO = 2;      // desde acá se dibujan los días uno por uno, a su tamaño real (nada se estira: el texto queda nítido)
export const ZOOM_MAX = 40;
/* Estaciones de Brasil (hemisferio sur), fechas fijas aproximadas: verano desde el 21-dic, otoño 20-mar, invierno 21-jun, primavera 23-sep. */
export const ESTACIONES = [
  { id: 'primavera', col: '#4fa85a' }, { id: 'verano', col: '#e8604c' }, { id: 'otono', col: '#b0702a' }, { id: 'invierno', col: '#4b7fc4' }
];
export const CAMBIOS = [{ md: '12-21', est: 1 }, { md: '03-20', est: 2 }, { md: '06-21', est: 3 }, { md: '09-23', est: 0 }];

const MS = 864e5, p2 = (n) => String(n).padStart(2, '0');
const num = (iso) => Date.UTC(+iso.slice(0, 4), +iso.slice(5, 7) - 1, +iso.slice(8, 10)) / MS;
const esc = (s) => String(s == null ? '' : s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
export const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
export function sumar(iso, n) { const d = new Date((num(iso) + n) * MS); return d.getUTCFullYear() + '-' + p2(d.getUTCMonth() + 1) + '-' + p2(d.getUTCDate()); }
export function diasEntre(a, b) { return num(b) - num(a); }
export function diaSemana(iso) { return new Date(num(iso) * MS).getUTCDay(); }
/** El año del disco va del 1-dic al 30-nov y contiene a `hoy`. */
export function ventanaAnio(hoy) {
  const y = +hoy.slice(0, 4), m = +hoy.slice(5, 7), y0 = m === 12 ? y : y - 1, ini = y0 + '-12-01';
  return { ini, n: diasEntre(ini, (y0 + 1) + '-12-01') };
}
/** 0 primavera · 1 verano · 2 otoño · 3 invierno (Brasil). */
export function estacionDe(iso) {
  const md = +iso.slice(5, 7) * 100 + +iso.slice(8, 10);
  return (md >= 1221 || md < 320) ? 1 : md < 621 ? 2 : md < 923 ? 3 : 0;
}

/* ---------- la geometría: un solo lugar para el tamaño del disco ---------- */
export function geometria(W, H, n) {
  const R = Math.max(40, Math.min(W, H) / 2 - 8);
  return { W, H, n, K: 360 / n, R, cx: W / 2, cy: H / 2, arc: 2 * Math.PI * R / n };   // arc: px por día en el borde con zoom 1
}
export const escalaPara = (dias, g) => clamp(g.H / (dias * g.arc), 1, ZOOM_MAX);
export function limitar(est, g) { return { vd: clamp(est.vd, -31, g.n + 31), sc: clamp(est.sc, 1, ZOOM_MAX) }; }
export const modoZoom = (est) => est.sc >= ZOOM_DISCO;
export function centrar(ent, iso, sc) { return { vd: diasEntre(ent.ini, iso) + 0.5, sc }; }

/* ---------- los gestos (puntos relativos a la caja del disco) ----------
   Orientación (Mauro, 7-dic): el disco arranca con el día 1 ARRIBA y avanza en sentido horario. De cerca se mira el CUARTO DERECHO (las 3 en punto):
   ahí los primeros días quedan arriba y los siguientes bajan, y cada día es un renglón horizontal que sale del borde derecho hacia el centro. */
const angDe = (g, p) => Math.atan2(p.x - g.cx, -(p.y - g.cy)) * 180 / Math.PI;
/** Un dedo: con el disco entero gira siguiendo al dedo; acercado se corre hacia arriba o abajo (como una lista). */
export function arrastrar(g, est, p0, p1) {
  let dd;
  if (est.sc < ZOOM_DISCO) { let da = angDe(g, p1) - angDe(g, p0); if (da > 180) da -= 360; if (da < -180) da += 360; dd = -da / g.K; }
  else dd = -(p1.y - p0.y) / (g.arc * est.sc);
  return limitar({ vd: est.vd + dd, sc: est.sc }, g);
}
/** Dos dedos: d0 y d1 son la distancia entre ellos antes y ahora. */
export const pellizcar = (g, est, d0, d1) => limitar({ vd: est.vd, sc: est.sc * d1 / (d0 || 1) }, g);
/** Qué día se tocó (índice desde `ini`) o null. */
export function tocar(g, est, p) {
  let qx, qy, rad;
  if (modoZoom(est)) {
    const Reff = g.R * est.sc, depth = Math.min(g.W - 16, 0.35 * Reff);
    qx = p.x - (g.W - 8 - Reff); qy = p.y - g.cy; rad = Math.hypot(qx, qy) / Reff;
    if (rad < (Reff - depth) / Reff - 0.01 || rad > 1.02) return null;
    return Math.floor((Math.atan2(qx, -qy) * 180 / Math.PI - 90) / g.K + est.vd);   // cerca: los días siguen derecho (pueden salir del año del disco)
  }
  qx = (p.x - g.cx + (est.sc - 1) * g.R) / est.sc; qy = (p.y - g.cy) / est.sc; rad = Math.hypot(qx, qy) / g.R;
  if (rad < 0.62 || rad > 1.03) return null;
  const phi = ((((Math.atan2(qx, -qy) * 180 / Math.PI) - 90 + est.vd * g.K) % 360) + 360) % 360;
  return Math.min(g.n - 1, Math.floor(phi / g.K));
}

/* ---------- el orden dentro del día: de izquierda (6:00, comienzo) a derecha (22:00, final) ---------- */
export const HORA_DESDE = 360, HORA_HASTA = 1320;
export function minutos(hora) { const m = /^(\d{1,2}):(\d{2})/.exec(hora || ''); return m ? +m[1] * 60 + +m[2] : null; }
/** items: [{ t (minutos o null), w (ancho en px) }] → [{ x, carril }]. Lo que no tiene hora va al comienzo. Si no entran en los carriles se SOLAPAN
    (el de la hora más tardía queda encima): la lista del día, abajo, siempre las muestra todas. */
export function distribuir(items, ancho, carriles) {
  const o = items.map((it, i) => ({ i, t: it.t == null ? HORA_DESDE : clamp(it.t, HORA_DESDE, HORA_HASTA), w: Math.min(it.w, ancho), x: 0, c: 0 })).sort((a, b) => a.t - b.t || a.i - b.i);
  const fin = new Array(Math.max(1, carriles)).fill(-99);
  o.forEach((x) => {
    x.x = clamp((x.t - HORA_DESDE) / (HORA_HASTA - HORA_DESDE) * (ancho - x.w), 0, Math.max(0, ancho - x.w));
    let c = fin.findIndex((f) => f <= x.x - 2);
    if (c < 0) { c = fin.indexOf(Math.min(...fin)); x.x = Math.min(Math.max(0, ancho - x.w), Math.max(x.x, fin[c] - Math.min(x.w * 0.55, 46))); }   // sin lugar: se solapa un poco
    x.c = c; fin[c] = x.x + x.w;
  });
  const r = []; o.forEach((x) => { r[x.i] = { x: x.x, carril: x.c }; }); return r;
}

/* ---------- vista de cerca: los días uno por uno, como renglones ---------- */
export function htmlZoom(g, est, ent) {
  const Reff = g.R * est.sc, depth = Math.min(g.W - 16, 0.35 * Reff);
  const rh = Math.max(2, 2 * Math.PI * (Reff - depth / 2) / g.n - 3);           // alto del renglón (ancho por el radio del medio: no se encimen adentro)
  const grande = rh >= 40, medio = rh >= 22, chico = rh >= 12;
  const hw = grande ? 60 : medio ? 46 : chico ? 22 : 0, tw = Math.max(20, depth - hw - 12 - 4);
  const ch = grande ? 22 : medio ? 17 : 8, carriles = Math.max(1, Math.floor((rh - 4) / (ch + 2)));
  const al = Math.asin(Math.min(1, (g.H / 2 + rh * 2) / Reff)) * 180 / Math.PI, m = Math.ceil(al / g.K) + 2, k0 = Math.floor(est.vd);
  const cxz = g.W - 8 - Reff;
  let out = '';
  for (let k = k0 - m; k <= k0 + m + 1; k++) {
    const iso = sumar(ent.ini, k), inf0 = ent.info(iso), ds = diaSemana(iso), th = (k + 0.5 - est.vd) * g.K, dd = +iso.slice(8, 10);
    const inf = inf0.peli ? Object.assign({}, inf0, { acts: [{ hora: '', titulo: '🎬 ' + inf0.peli, fuente: 'tele' }].concat(inf0.acts) }) : inf0;   // la película que eligen va como un cartelito más
    const cls = 'dsc-c m' + (+iso.slice(5, 7) % 2) + (inf.tele ? ' tele' : '') + (iso === ent.hoy ? ' hoy' : '') + (iso === ent.sel ? ' sel' : '') + (iso < ent.hoy ? ' pas' : '') + (ds === 0 || ds === 6 ? ' fin' : '');
    const st = 'left:' + (g.W - 8 - depth).toFixed(2) + 'px;top:' + (g.cy - rh / 2).toFixed(2) + 'px;width:' + depth.toFixed(2) + 'px;height:' + rh.toFixed(2) + 'px;transform-origin:' + (depth - Reff).toFixed(2) + 'px ' + (rh / 2).toFixed(2) + 'px;transform:rotate(' + th.toFixed(3) + 'deg)';
    let cab = '';
    if (hw) {
      cab = '<b class="dsc-n" style="font-size:' + (grande ? 18 : medio ? 14 : 10) + 'px">' + dd + '</b>';
      if (medio) cab += '<span class="dsc-l">' + esc(grande ? ent.corto(iso) : ent.corto(iso).slice(0, 1).toUpperCase()) + (dd === 1 ? ' ' + esc(ent.mesCorto(iso)) : '') + '</span>';
      if (grande && inf.tele) cab += '<span class="dsc-v">📺 ' + esc(inf.elige) + '</span>';
      else if (medio && inf.tele) cab += '<span class="dsc-v">📺</span>';
    }
    const items = inf.acts.map((a) => {
      const txt = (a.hora ? a.hora + ' ' : '') + a.titulo;
      if (!chico) return { t: minutos(a.hora), w: 7, a, txt, dot: true };
      if (!medio) return { t: minutos(a.hora), w: 30, a, txt, bar: true };
      return { t: minutos(a.hora), w: Math.min(tw, 16 + txt.length * (grande ? 7.2 : 6.1)), a, txt };
    });
    const pos = distribuir(items, tw, carriles);
    let tl = '';
    if (hw) [8, 12, 16, 20].forEach((hr) => { tl += '<s class="dsc-h" style="left:' + ((hr * 60 - HORA_DESDE) / (HORA_HASTA - HORA_DESDE) * tw).toFixed(1) + 'px">' + (grande ? '<u>' + hr + '</u>' : '') + '</s>'; });
    const lh = carriles * (ch + 2) - 2, y0 = Math.max(0, (rh - lh) / 2 - 1);
    items.forEach((it, i) => {
      const y = (it.dot || it.bar) ? (rh - (it.dot ? 7 : 6)) / 2 - 1 : y0 + pos[i].carril * (ch + 2);
      tl += it.dot ? '<i class="dsc-k dot ' + it.a.fuente + '" style="left:' + pos[i].x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px"></i>'
        : it.bar ? '<i class="dsc-k brr ' + it.a.fuente + '" style="left:' + pos[i].x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;width:30px"></i>'
        : '<i class="dsc-k ' + it.a.fuente + '" style="left:' + pos[i].x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;width:' + it.w.toFixed(1) + 'px;height:' + ch + 'px;line-height:' + (ch - 3) + 'px;font-size:' + (grande ? 12 : 10.5) + 'px;z-index:' + (2 + i) + '">' + esc(it.txt) + '</i>';
    });
    if (!inf.acts.length && medio) tl += '<em class="dsc-lb">' + esc(ent.libre) + '</em>';
    out += '<div class="' + cls + '" data-d="' + iso + '" style="' + st + '">' + (hw ? '<div class="dsc-hd" style="width:' + hw + 'px">' + cab + '</div>' : '') +
      '<div class="dsc-t">' + tl + '</div><i class="dsc-j' + (inf.juego ? ' si' : '') + '"></i><i class="dsc-e" style="background:' + ESTACIONES[estacionDe(iso)].col + '"></i></div>';
  }
  return out;
}

/* ---------- vista de lejos: el disco entero ---------- */
function conic(runs) { return 'conic-gradient(from 0deg,' + runs.map((r) => r.c + ' ' + r.a.toFixed(3) + 'deg ' + r.b.toFixed(3) + 'deg').join(',') + ')'; }
function ring(g, r1, r2, bg) {
  const R = g.R, m = 'radial-gradient(closest-side,transparent ' + r1 * 100 + '%,#000 ' + (r1 * 100 + 0.3) + '%,#000 ' + r2 * 100 + '%,transparent ' + (r2 * 100 + 0.3) + '%)';
  return '<div class="dsc-r" style="left:' + (g.cx - R) + 'px;top:' + (g.cy - R) + 'px;width:' + 2 * R + 'px;height:' + 2 * R + 'px;background:' + bg + ';-webkit-mask:' + m + ';mask:' + m + '"></div>';
}
function barra(g, th, r1, r2, wpx, cls, extra) {
  const R = g.R, h = (r2 - r1) * R;
  return '<div class="' + cls + '" style="left:' + (g.cx - wpx / 2).toFixed(2) + 'px;top:' + (g.cy - r2 * R).toFixed(2) + 'px;width:' + wpx.toFixed(2) + 'px;height:' + h.toFixed(2) + 'px;transform-origin:' + (wpx / 2).toFixed(2) + 'px ' + (r2 * R).toFixed(2) + 'px;transform:rotate(' + th.toFixed(3) + 'deg);' + (extra || '') + '"></div>';
}
export const transformGiro = (g, est) => 'translateX(' + (-(est.sc - 1) * g.R).toFixed(1) + 'px) scale(' + est.sc.toFixed(3) + ') rotate(' + (90 - est.vd * g.K).toFixed(3) + 'deg)';   // el día `vd` queda a las 3 en punto, como en la vista de cerca
export function htmlGiro(g, est, ent) {
  const n = g.n, K = g.K, dl = 3.5 * K;
  // estaciones: tramos del mismo color, con unos días de mezcla en cada cambio
  const tr = []; let a = 0, e0 = estacionDe(ent.ini);
  for (let i = 1; i <= n; i++) { const e = i < n ? estacionDe(sumar(ent.ini, i)) : -1; if (e !== e0) { tr.push({ e: e0, a, b: i }); a = i; e0 = e; } }
  const est2 = tr.map((t, j) => ({ c: ESTACIONES[t.e].col, a: (t.a === 0 ? 0 : t.a * K + dl), b: (t.b === n ? 360 : t.b * K - dl) }));
  // meses alternados
  const mes = []; let ma = 0;
  for (let i = 1; i <= n; i++) if (i === n || sumar(ent.ini, i).slice(8) === '01') { mes.push({ c: mes.length % 2 ? 'var(--mes1)' : 'var(--mes0)', a: ma * K, b: i * K }); ma = i; }
  // días de juego
  const ju = []; let ja = -1;
  for (let i = 0; i <= n; i++) { const j = i < n && ent.info(sumar(ent.ini, i)).juego; if (j && ja < 0) ja = i; if (!j && ja >= 0) { ju.push({ c: 'var(--ok)', a: ja * K, b: i * K }); ja = -1; } }
  let h = '<div class="dsc-g" id="dscGiro" style="width:' + g.W + 'px;height:' + g.H + 'px;transform:' + transformGiro(g, est) + '">' +
    ring(g, 0.62, 0.78, conic(mes)) + ring(g, 0.78, 0.84, conic(est2)) + (ju.length ? ring(g, 0.985, 1.0, conic(ju.map((r, i, arr) => r).reduce((o, r, i, arr) => { if (i === 0 && r.a > 0) o.push({ c: 'transparent', a: 0, b: r.a }); if (i > 0) o.push({ c: 'transparent', a: arr[i - 1].b, b: r.a }); o.push(r); if (i === arr.length - 1 && r.b < 360) o.push({ c: 'transparent', a: r.b, b: 360 }); return o; }, []))) : '');
  const wpx = 2 * Math.PI * 0.99 * g.R / n * 0.9;
  for (let i = 0; i < n; i++) {
    const iso = sumar(ent.ini, i), inf = ent.info(iso), th = (i + 0.5) * K;
    h += barra(g, th, 0.84, 0.985, wpx, 'dsc-d m' + (+iso.slice(5, 7) % 2) + (inf.tele ? ' tele' : '') + (iso === ent.hoy ? ' hoy' : '') + (iso < ent.hoy ? ' pas' : ''));
    if (inf.acts.length) h += barra(g, th, 0.955, 0.985, wpx, 'dsc-d act');
  }
  for (let i = 0; i < 12; i++) {
    const m0 = (11 + i) % 12, y = +ent.ini.slice(0, 4) + (i > 0 ? 1 : 0), a0 = y + '-' + p2(m0 + 1) + '-01', a = Math.max(0, diasEntre(ent.ini, a0)), b = i === 11 ? n : diasEntre(ent.ini, sumar(a0, 31).slice(0, 8) + '01');
    const th = ((a + b) / 2) * K, rr = 0.7, w = 64, hh = 14;
    h += '<div class="dsc-m" style="left:' + (g.cx - w / 2) + 'px;top:' + (g.cy - rr * g.R - hh / 2).toFixed(1) + 'px;width:' + w + 'px;height:' + hh + 'px;line-height:' + hh + 'px;transform-origin:' + (w / 2) + 'px ' + (rr * g.R + hh / 2).toFixed(1) + 'px;transform:rotate(' + th.toFixed(2) + 'deg)">' + esc(ent.mesLargo(m0)) + '</div>';
  }
  const si = diasEntre(ent.ini, ent.sel);
  if (si >= 0 && si < n) h += barra(g, (si + 0.5) * K, 0.8, 1.0, wpx * 1.1, 'dsc-sel');
  return h + '</div>';
}
