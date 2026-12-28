// musica-1.js — la práctica de música de los chicos en BandoMaps (casapuntos-42, 28-dic-2026). Sin DOM propio, sin base y sin red.
//
// Tres cosas: el CONTADOR que corre adentro de BandoMaps (sólo en nuestra APK), las CUENTAS de lo que contó, y las IDEAS para lo que sigue.
// Mauro: «ir guardando un historial de la evolución y de lo que ha ido practicando. En base a eso va a haber una pantalla que me va a
// permitir ir proponiéndole desarrollos más avanzados o otros ejercicios o otras canciones».
// Las ideas salen de reglas fijas y a la vista (no hay IA): proponen, y decide un adulto. Los textos van en castellano con {0}, y los traduce la página.
export const VERSION = 'musica-1.0';
export const MEDIA_HORA = 30, PUNTOS = 1;   // Mauro, 28-dic: «le ponemos un punto a la práctica si es por lo menos media hora»
export const TABS = { guiada: 'práctica guiada', cancion: 'canciones', acordeon: 'acordeón', bandoneon: 'bandoneón', colors: 'colores', circle: 'círculo de quintas' };
export const NOTAS = ['Do', 'Do#', 'Re', 'Re#', 'Mi', 'Fa', 'Fa#', 'Sol', 'Sol#', 'La', 'La#', 'Si'];

/* Viaja como TEXTO y corre adentro de BandoMaps: no puede usar nada de afuera de la función. Sólo mira, no cambia nada allá.
   Un segundo cuenta si hubo un toque en los últimos 2 minutos (como mide BandoMaps) o si la canción avanzó: quien toca su instrumento no toca la pantalla. */
export function contador() {
  if (window.__cp) return;
  var r = window.__cp = { min: {}, can: {}, ej: {}, notas: {}, a: 0, f: 0 }, ult = Date.now(), toque = 0, tit = '', antes = '';
  ['pointerdown', 'keydown'].forEach(function (e) { window.addEventListener(e, function () { toque = Date.now() }, true) });
  function envolver(n, suma) {
    var o = window[n]; if (typeof o !== 'function' || o.cp) return;
    window[n] = function () { try { toque = Date.now(); suma.apply(null, arguments) } catch (e) { } return o.apply(this, arguments) }; window[n].cp = 1;
  }
  function par(m, k, a, f) { k = String(k).slice(0, 40); if (!m[k] && Object.keys(m).length > 60) return; var x = m[k] = m[k] || { a: 0, f: 0 }; x.a += a; x.f += f }
  setInterval(function () {
    try {
      var ya = Date.now(), dt = Math.min(ya - ult, 3000) / 60000; ult = ya;
      envolver('__medir', function (ej, bien, pc) { r[bien ? 'a' : 'f']++; par(r.ej, ej, bien ? 1 : 0, bien ? 0 : 1); if (pc >= 0 && pc < 12) par(r.notas, pc, bien ? 1 : 0, bien ? 0 : 1) });
      envolver('__medirLote', function (ej, a, f) { r.a += a | 0; r.f += f | 0; par(r.ej, ej, a | 0, f | 0) });
      var tab = window.__tab || ''; if (document.hidden || !tab) return;
      var pct = 0, vel = 0, va = '', d = tab === 'acordeon' && document.querySelector('[role="dialog"][aria-label^="Practicar "]');
      if (d) {
        tit = d.getAttribute('aria-label').slice(10);
        var v = d.querySelector('[aria-label="Velocidad"]'); if (v) vel = parseInt(v.textContent, 10) || 0;
      } else if (tab !== 'cancion') tit = '';
      if (d || tab === 'cancion') (d || document).querySelectorAll(d ? 'span' : 'p').forEach(function (p) {
        var t = p.textContent, m = /^♫ (.+?) · /.exec(t), n = /(?:^|· )(\d+) de (\d+)( · |$)/.exec(t); if (!n || !+n[2]) return;
        if (m && !d) { tit = m[1]; var w = / · (\d+) %$/.exec(t); if (w) vel = +w[1] }
        va = n[0]; pct = Math.round(100 * n[1] / n[2]);
      });
      if (va && va !== antes) { if (antes) toque = Math.max(toque, ya - 60000); antes = va }
      if (ya - toque > 120000) return;
      r.min[tab] = (r.min[tab] || 0) + dt;
      if (tit && (r.can[tit] || Object.keys(r.can).length < 30)) {
        var c = r.can[tit] = r.can[tit] || { min: 0, pct: 0, vel: 0 };
        c.min += dt; c.pct = Math.max(c.pct, pct); if (vel) c.vel = Math.max(c.vel, vel);
      }
    } catch (e) { }
  }, 1000);
}

const num = (v) => (Number.isFinite(+v) && +v > 0 ? +v : 0), r1 = (v) => Math.round(v * 10) / 10;
export const vacio = () => ({ min: 0, tabs: {}, can: {}, ej: {}, notas: {}, a: 0, f: 0 });
/** Suma un contador (o un `rep` ya guardado) adentro de `s`. */
function sumar(s, x) {
  if (!x || typeof x !== 'object') return s;
  s.a += num(x.a); s.f += num(x.f);
  const tabs = x.tabs || x.min;
  if (tabs && typeof tabs === 'object') for (const t of Object.keys(tabs)) { const v = num(tabs[t]); s.tabs[t] = (s.tabs[t] || 0) + v; s.min += v }
  for (const t of Object.keys(x.can || {})) { const c = s.can[t] = s.can[t] || { min: 0, pct: 0, vel: 0 }, y = x.can[t] || {}; c.min += num(y.min); c.pct = Math.max(c.pct, Math.min(100, num(y.pct))); c.vel = Math.max(c.vel, num(y.vel)) }
  for (const g of ['ej', 'notas']) for (const k of Object.keys(x[g] || {})) { const c = s[g][k] = s[g][k] || { a: 0, f: 0 }, y = x[g][k] || {}; c.a += num(y.a); c.f += num(y.f) }
  return s;
}
/** Lo que guardó la APK ({inicio: contador}, una entrada por vez que entró) → un solo reporte, o null si no contó nada. */
export function reporte(crudo) {
  let o; try { o = typeof crudo === 'string' ? JSON.parse(crudo || '{}') : crudo } catch (e) { return null }
  const s = Object.values(o || {}).reduce(sumar, vacio());
  if (s.min < .3 && !s.a && !s.f) return null;
  s.min = r1(s.min); for (const t in s.tabs) s.tabs[t] = r1(s.tabs[t]); for (const t in s.can) s.can[t].min = r1(s.can[t].min);
  return s;
}
export const mm = (v) => Math.max(1, Math.floor(v + .05)) + ' min';
const orden = (m, de) => Object.keys(m).filter((t) => de(m[t]) >= .3).sort((p, q) => de(m[q]) - de(m[p]));
/** «12 min · La Cumparsita (8 min, 80 %) · 45 aciertos, 3 errores» */
export function texto(s) {
  if (!s) return '';
  const cs = orden(s.can, (c) => c.min).slice(0, 2).map((t) => t.slice(0, 34) + ' (' + mm(s.can[t].min) + (s.can[t].pct ? ', ' + s.can[t].pct + ' %' : '') + ')');
  const ts = orden(s.tabs, (v) => v).filter((t) => TABS[t] && !(cs.length && (t === 'cancion' || t === 'acordeon'))).slice(0, 2).map((t) => TABS[t]);
  return [mm(s.min)].concat(cs, ts, s.a || s.f ? [s.a + ' aciertos, ' + s.f + ' errores'] : []).join(' · ');
}

/** Los minutos practicados ese día según las prácticas guardadas. */
export const minutosDelDia = (l, kid, dia) => l.reduce((n, p) => n + (p.tipo === 'practica' && p.kid === kid && p.dia === dia ? num(p.min) : 0), 0);

const dif = (a, b) => Math.round((Date.parse(b + 'T12:00:00Z') - Date.parse(a + 'T12:00:00Z')) / 864e5);
/** La evolución de un chico: `semanas` (8, la última es la de estos 7 días), canciones, notas que cuestan y precisión. */
export function evolucion(l, kid, hoy) {
  const ps = l.filter((p) => p.tipo === 'practica' && p.kid === kid && p.dia <= hoy).sort((a, b) => (a.dia === b.dia ? num(b.ms) - num(a.ms) : a.dia < b.dia ? 1 : -1));
  const semanas = Array.from({ length: 8 }, () => ({ min: 0, a: 0, f: 0, dias: new Set() })), can = {}, tot = vacio(), rec = vacio();
  for (const p of ps) {
    const w = 7 - Math.floor(dif(p.dia, hoy) / 7), rep = p.rep || {}; sumar(tot, rep); if (dif(p.dia, hoy) < 28) sumar(rec, rep);
    if (w >= 0) { semanas[w].min += num(p.min); semanas[w].a += num(rep.a); semanas[w].f += num(rep.f); semanas[w].dias.add(p.dia) }
    for (const t of Object.keys(rep.can || {})) { const y = rep.can[t], c = can[t] = can[t] || { titulo: t, min: 0, pct: 0, vel: 0, veces: 0, ultimo: p.dia, primero: p.dia }; c.min += num(y.min); c.pct = Math.max(c.pct, num(y.pct)); c.vel = Math.max(c.vel, num(y.vel)); c.veces++; c.primero = p.dia }
  }
  const flojas = Object.keys(rec.notas).map((k) => ({ nota: NOTAS[k], n: rec.notas[k].a + rec.notas[k].f, mal: rec.notas[k].f / (rec.notas[k].a + rec.notas[k].f || 1) })).filter((x) => x.nota && x.n >= 8 && x.mal >= .3).sort((a, b) => b.mal - a.mal).slice(0, 3);
  return { practicas: ps, semanas: semanas.map((s) => ({ min: Math.round(s.min), a: s.a, f: s.f, dias: s.dias.size })), canciones: Object.values(can).filter((c) => c.min >= .5).sort((a, b) => (a.ultimo < b.ultimo ? 1 : a.ultimo > b.ultimo ? -1 : b.min - a.min)),
    total: Math.round(ps.reduce((n, p) => n + num(p.min), 0)), flojas, reciente: rec, precision: tot.a + tot.f ? Math.round(100 * tot.a / (tot.a + tot.f)) : null };
}
/** Ideas para proponerle, de lo que muestra su práctica: [{t: 'texto con {0}', a: [...]}]. */
export function ideas(e, hoy) {
  const out = [], x = (t, ...a) => out.push({ t, a }), p0 = e.practicas[0], r = e.reciente;
  if (!p0) return out;
  const hace = dif(p0.dia, hoy); if (hace >= 5) x('Hace {0} días que no practica: volver con una sesión corta de lo que más le gusta', hace);
  e.canciones.filter((c) => dif(c.ultimo, hoy) < 28).slice(0, 3).forEach((c) => {
    if (c.pct >= 95 && c.vel && c.vel < 95) x('Tocar «{0}» más rápido: al {1} %', c.titulo, Math.min(100, c.vel + 10));
    else if (c.pct >= 95) x('Ya llega al final de «{0}»: una canción nueva', c.titulo);
    else if (c.pct && c.min >= 10) x('Seguir «{0}» desde el {1} %, por partes', c.titulo, c.pct);
  });
  const n = r.a + r.f; if (n >= 20 && r.a / n < .7) x('Tocar más despacio: acierta {0} de cada 10', Math.round(10 * r.a / n));
  if (n >= 60 && r.a / n >= .9) x('Acierta casi todo: un ejercicio de un nivel más');
  if (e.flojas.length) x('Ejercicios con las notas que le cuestan: {0}', e.flojas.map((f) => f.nota).join(', '));
  if (r.min >= 60 && !(r.tabs.guiada >= 5) && !Object.keys(r.ej).some((k) => /^acordeon-(?!cancion)/.test(k))) x('Sumar 10 minutos de ejercicios: en el último mes tocó sólo canciones o juegos');
  return out.slice(0, 5);
}
