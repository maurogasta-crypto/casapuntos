// ─────────────────────────────────────────────────────────────────────────────
// conector-1.js — El CONTRATO de Casa de Puntos. Sello: conector-1.6
//
// conector-1.5 (25-dic-2026, Mauro: «que los dos, cuando quieran, puedan pasarle puntos al otro»): `regalo` arma los dos movimientos de un pase
// (ids `regalo-…-da` y `regalo-…-recibe`, tipo `tarea`: sin reglas nuevas) y `activos` los trata como UNA cosa: anulado uno, anulados los dos.
//
// conector-1.4 (24-dic-2026, «Crear mi cuenta»): `registrar` y `olvide`; y `estado` distingue una cuenta con permiso de una que todavía espera
// (`cb(null, { espera: true, mail })`): apenas el dueño la aprueba, avisa solo.
//
// conector-1.2 (2-dic-2026, Mauro: «empezar a contar de cero a partir de tal momento, sin borrar el historial»): el movimiento
// `ajuste` (lo crea «Empezar de cero» en la app, con el código) cuenta en el saldo; `saldoHasta` dice cuánto había hasta un momento.
//
// Por acá, y sólo por acá, otra app (Timón) LEE y ACTÚA sobre Casa de Puntos (regla 2 de ARQUITECTURA de `datos`:
// «un negocio se muestra en Timón por su contrato»). Lo que se puede usar está en `OFRECE`; el banco de Timón falla
// si usa otra cosa. Un cambio incompatible es un `conector-2.js` nuevo, al lado de éste.
//
// Y la cuenta de los puntos vive UNA vez, acá (regla 3, «lo que se calcula, se calcula una vez»): la página de los
// chicos (`index.html`) importa estas mismas funciones puras, así que Timón y la app nunca dan números distintos.
//
// Base: `casapuntos-743e8`, con la cuenta de la casa (Mauro, 1-dic-2026: «Timón usa la cuenta de la casa»).
// El SDK lo elige quien llama (`cargar({ sdk })`), para que Timón no baje un segundo SDK entero.
// Diferido: nada de Firebase corre al importar este archivo.
// ─────────────────────────────────────────────────────────────────────────────

export const VERSION = 'conector-1.6';
export const OFRECE = Object.freeze({
  puro: Object.freeze(['activos', 'saldo', 'saldoHasta', 'cuenta', 'vecesDelDia', 'diasEntre', 'sumarDias', 'planTele', 'esDiaDeJuego', 'premios', 'regalo', 'parDeRegalo', 'resumen']),
  base: Object.freeze(['estado', 'entrar', 'registrar', 'olvide', 'salir', 'escuchar', 'aprobar', 'rechazar', 'crearActividad', 'publicarAgenda'])
});

const SDK_DEF = 'https://www.gstatic.com/firebasejs/10.12.2/';
const CONFIG = {
  apiKey: 'AIzaSyD7N5xyOLqGQfT_UP-oJDWI5wUUusUjZNI',
  authDomain: 'casapuntos-743e8.firebaseapp.com',
  projectId: 'casapuntos-743e8',
  storageBucket: 'casapuntos-743e8.firebasestorage.app',
  messagingSenderId: '908599551139',
  appId: '1:908599551139:web:1a25a858976b929835cb16'
};
export const PREMIOS_DEF = Object.freeze([{ pts: 10, texto: '30 minutos de videojuegos' }, { pts: 20, texto: '1 hora de videojuegos' }]);
export const JUEGO_DEF = Object.freeze({ inicio: '2026-12-01', cada: 2 });
export const TELE_DEF = Object.freeze({ registroDesde: '2026-12-01', inicio: '2026-12-03', ciclo: ['tele', 'sin', 'sin'], electores: ['yacko', 'flor', 'kala', 'mauro'] });

/* ── LA CUENTA (puro: sin Firebase, sin pantalla) ───────────────────────── */

/** El id de la otra mitad de un pase de puntos ('' si no es un pase). */
export function parDeRegalo(id) {
  const m = /^(regalo-.+-)(da|recibe)$/.exec(String(id || ''));
  return m ? m[1] + (m[2] === 'da' ? 'recibe' : 'da') : '';
}
/** Los dos movimientos de pasarle puntos a otro chico: se guardan juntos (un lote). `de` y `para` son { id, name }. */
export function regalo(de, para, pts, clave) {
  return [
    { id: 'regalo-' + clave + '-da', datos: { tipo: 'tarea', task: 'regalo-da', kid: de.id, pts: -pts, nombre: '🎁 Le pasó puntos a ' + para.name } },
    { id: 'regalo-' + clave + '-recibe', datos: { tipo: 'tarea', task: 'regalo-recibe', kid: para.id, pts, nombre: '🎁 ' + de.name + ' le pasó puntos' } }
  ];
}
/** Los movimientos que valen: sin los anulados por un `deshacer`, y sin los `deshacer` mismos. */
export function activos(movs) {
  const anulados = {};
  for (const m of movs || []) if (m && m.tipo === 'deshacer' && m.deshace) { anulados[m.deshace] = 1; const par = parDeRegalo(m.deshace); if (par) anulados[par] = 1 }
  return (movs || []).filter((m) => m && !anulados[m.id] && m.tipo !== 'deshacer');
}
/** Qué movimientos mueven el saldo: lo que suma o resta, lo canjeado y los ajustes de «Empezar de cero». */
export function cuenta(m) { return m && (m.tipo === 'tarea' || m.tipo === 'premio' || m.tipo === 'ajuste') }
/** El saldo de un chico: lo que sumó y restó, menos lo canjeado, más los ajustes. */
export function saldo(movs, kid) {
  return activos(movs).reduce((a, m) => a + ((m.kid === kid && cuenta(m)) ? (Number(m.pts) || 0) : 0), 0);
}
const tiempoDe = (m) => (typeof m.corte === 'number') ? m.corte
  : (typeof m.ms === 'number' ? m.ms : (m.at && typeof m.at.toMillis === 'function' ? m.at.toMillis() : Date.now()));
/** El saldo de un chico con lo anterior a `corte` (ms): lo que «Empezar de cero» lleva a cero. Un ajuste —o una línea corregida o agregada «entre medio»— vale en su `corte`. */
export function saldoHasta(movs, kid, corte) {
  return activos(movs).reduce((a, m) => a + ((m.kid === kid && cuenta(m) && tiempoDe(m) < corte) ? (Number(m.pts) || 0) : 0), 0);
}
/** Cuántas veces vale hoy una actividad de un chico. */
export function vecesDelDia(movs, kid, task, dia) {
  return activos(movs).filter((m) => m.tipo === 'tarea' && m.kid === kid && m.task === task && m.dia === dia).length;
}
export function diasEntre(a, b) { return Math.round((Date.parse(b + 'T12:00:00Z') - Date.parse(a + 'T12:00:00Z')) / 864e5) }
export function sumarDias(d, n) { const x = new Date(Date.parse(d + 'T12:00:00Z') + n * 864e5); return x.toISOString().slice(0, 10) }
/** La tele de un día: un día con tele y dos sin; cada día de tele elige el que sigue en `electores`. */
export function planTele(tele, dia) {
  const c = tele || TELE_DEF, L = c.ciclo.length, n = diasEntre(c.inicio, dia), pos = ((n % L) + L) % L;
  if (c.ciclo[pos] !== 'tele') return { tele: false, n: pos, de: L - 1 };
  const E = c.electores, v = Math.floor(n / L);
  return { tele: true, elige: E[((v % E.length) + E.length) % E.length] };
}
/** Día de videojuegos: uno sí y uno no desde `inicio` (o cada `cada` días). */
export function esDiaDeJuego(juego, dia) {
  const j = juego || JUEGO_DEF, c = Math.max(1, j.cada || 2), n = diasEntre(j.inicio, dia);
  return ((n % c) + c) % c === 0;
}
/** Los niveles del premio, de menor a mayor (si faltan, los de siempre). */
export function premios(cfg) {
  const p = cfg && Array.isArray(cfg.premios) && cfg.premios.length ? cfg.premios : PREMIOS_DEF;
  return p.slice().sort((a, b) => a.pts - b.pts);
}
/** Todo lo que Timón muestra de un día, ya armado. */
export function resumen({ cfg, movs = [], tele = {}, actividades = [], agenda = [] }, hoy) {
  const kids = (cfg && cfg.kids) || [], tasks = (cfg && cfg.tasks) || [];
  const act = activos(movs);
  const chicos = kids.map((k) => {
    const porTarea = {};
    for (const m of act) if (m.kid === k.id && m.tipo === 'tarea' && m.dia === hoy) {
      const cfgT = tasks.find((t) => t.id === m.task) || {};
      const g = porTarea[m.task] || (porTarea[m.task] = { task: m.task, nombre: cfgT.name || String(m.nombre || m.task).replace(/ \(juntos\)$/, '').replace(/^🎁 /, ''), icono: cfgT.icon || (parDeRegalo(m.id) ? '🎁' : '⭐'), veces: 0, pts: 0 });
      g.veces++; g.pts += Number(m.pts) || 0;
    }
    return { id: k.id, nombre: k.name, saldo: saldo(movs, k.id), hoy: Object.values(porTarea) };
  });
  const niveles = premios(cfg), minimo = chicos.length ? Math.min(...chicos.map((c) => c.saldo)) : 0;
  return {
    hoy, chicos, niveles,
    juego: esDiaDeJuego(cfg && cfg.juego, hoy),
    alcanzados: chicos.length ? niveles.filter((p) => minimo >= p.pts) : [],
    tele: { plan: planTele(cfg && cfg.tele, hoy), registro: tele[hoy] || null },
    propuestas: actividades.filter((a) => a.estado === 'propuesta').sort((a, b) => String(a.dia).localeCompare(String(b.dia))),
    proximas: actividades.filter((a) => a.estado === 'aprobada' && a.dia >= hoy).sort((a, b) => String(a.dia).localeCompare(String(b.dia))),
    agenda: agenda || [],
    nombres: Object.fromEntries(kids.concat((cfg && cfg.adultos) || []).map((p) => [p.id, p.name]))
  };
}

/* ── LA BASE (con la sesión de la casa) ──────────────────────────────────── */

export async function cargar({ sdk = SDK_DEF } = {}) {
  const [a, fs, au] = await Promise.all([import(sdk + 'firebase-app.js'), import(sdk + 'firebase-firestore.js'), import(sdk + 'firebase-auth.js')]);
  const app = a.getApps().find((x) => x.name === 'casapuntos') || a.initializeApp(CONFIG, 'casapuntos');
  const db = fs.getFirestore(app);
  // conector-1.6: sin la ventanita de Google, que en Safari (el iPad) deja la sesión esperando
  const auth = ((x) => { try { return au.initializeAuth(x, { persistence: [au.indexedDBLocalPersistence, au.browserLocalPersistence, au.browserSessionPersistence] }); } catch { return au.getAuth(x); } })(app);
  const quien = () => ({ por: auth.currentUser ? auth.currentUser.uid : '', porNombre: 'Timón' });
  return {
    /** Avisa si hay una sesión CON PERMISO (`cb({ mail })`) o no (`cb(null)`). Una cuenta creada que espera permiso: `cb(null, { espera: true, mail })`;
     *  cuando se la da el dueño avisa solo. Sin señal vale la sesión, como siempre. Devuelve con qué dejar de escuchar. */
    estado(cb) {
      let dejar = null, ultimo;
      const dar = (clave, ...a) => { if (clave !== ultimo) { ultimo = clave; cb(...a) } };
      const soltar = () => { if (dejar) { dejar(); dejar = null } };
      const fin = au.onAuthStateChanged(auth, (u) => {
        soltar(); ultimo = undefined;
        if (!u) return dar('no', null);
        const mail = u.email || '';
        dejar = fs.onSnapshot(fs.doc(db, 'usuarios', u.uid), (s) => {
          if ((s.exists() && s.data().activo !== false) || (!s.exists() && s.metadata.fromCache)) dar('si', { mail });
          else dar('espera', null, { espera: true, mail });
        }, () => dar('si', { mail }));
      });
      return () => { soltar(); fin() };
    },
    entrar: (mail, clave) => au.signInWithEmailAndPassword(auth, mail, clave),
    /** «Crear mi cuenta» (alta.js de `datos`): crea la cuenta y deja el pedido; el permiso lo da el dueño. Devuelve { estado, texto }. */
    async registrar(mail, clave, nombre) {
      const A = await import('https://maurogasta-crypto.github.io/datos/alta.js');
      const r = await A.registrar(Object.assign({ auth, db }, au, fs), { mail, clave, nombre });
      return { estado: r.estado, texto: A.decir(r) };
    },
    olvide: (mail) => au.sendPasswordResetEmail(auth, mail),
    salir: () => au.signOut(auth),
    /** Escucha todo y entrega el `resumen` de hoy cada vez que algo cambia. */
    escuchar(cb, hoyFn, alFallar = () => {}) {
      const st = { cfg: null, movs: [], tele: {}, actividades: [], agenda: [] };
      const dar = () => { if (st.cfg) cb(resumen(st, hoyFn())) };
      const subs = [
        fs.onSnapshot(fs.doc(db, 'hogar', 'config'), (s) => { st.cfg = s.exists() ? s.data() : null; dar() }, alFallar),
        fs.onSnapshot(fs.collection(db, 'movimientos'), (s) => { st.movs = s.docs.map((d) => Object.assign(d.data(), { id: d.id })); dar() }, alFallar),
        fs.onSnapshot(fs.collection(db, 'tele'), (s) => { st.tele = {}; s.docs.forEach((d) => { st.tele[d.id] = d.data() }); dar() }, alFallar),
        fs.onSnapshot(fs.collection(db, 'actividades'), (s) => { st.actividades = s.docs.map((d) => Object.assign(d.data(), { id: d.id })); dar() }, alFallar),
        fs.onSnapshot(fs.doc(db, 'agenda', 'timon'), (s) => { st.agenda = (s.exists() && Array.isArray(s.data().eventos)) ? s.data().eventos : []; dar() }, alFallar)
      ];
      return () => subs.forEach((u) => { try { u() } catch (e) { } });
    },
    /** Aprobar una propuesta de los chicos (con cambios si hace falta: título, día, hora, para, puntos). */
    aprobar: (id, cambios = {}) => fs.setDoc(fs.doc(db, 'actividades', id), Object.assign({}, cambios, { estado: 'aprobada', revisadoPor: 'Timón', actualizadoEn: fs.serverTimestamp() }), { merge: true }),
    rechazar: (id) => fs.setDoc(fs.doc(db, 'actividades', id), { estado: 'rechazada', revisadoPor: 'Timón', actualizadoEn: fs.serverTimestamp() }, { merge: true }),
    /** Una actividad para los chicos, ya aprobada (si lleva puntos, ese día aparece entre sus tareas con una ⭐). */
    crearActividad: ({ titulo, dia, hora = '', para = 'todos', pts = 0 }) => fs.addDoc(fs.collection(db, 'actividades'),
      Object.assign({ titulo: String(titulo).slice(0, 80), dia, hora, para, pts: Number(pts) || 0, estado: 'aprobada', origen: 'timon', at: fs.serverTimestamp() }, quien())),
    /** Lo que la agenda de Timón tiene para los chicos en los próximos días, ya armado (regla 3). Reemplaza lo anterior. */
    publicarAgenda: (eventos) => fs.setDoc(fs.doc(db, 'agenda', 'timon'), { eventos: (eventos || []).slice(0, 200), actualizadoEn: fs.serverTimestamp() })
  };
}
