# El disco del año — diseño, decisiones y cómo portarlo a Timón

> Casa de Puntos (casapuntos-27, 7-dic-2026). Pedido de Mauro: «una visualización del año entero con todos los días […] que arranque con un zoom que
> visualice la semana y que se pueda agrandar o achicar con dos dedos y correr para un lado y para el otro con un dedo solo»; después, «que no sea
> una línea, que sea un disco, y que se muestren en colores los cambios de estación para Brasil»; y por último: «que la barra del día se pueda ver
> completamente […] con espacios para las actividades ordenados en un criterio temporal desde arriba (inicio del día) hasta abajo (final del día)
> […] y al tocar la barra se desarrolla abajo la lista con más detalles. **Lo vamos a implementar también en Timón: que todo quede documentado.**»

## 1. Qué es (lo que ve el usuario)
- **Un disco**: el año va de 1-dic a 30-nov (365 o 366 días) dando la vuelta, con el día 1 arriba y sentido horario.
- **Anillos** (de afuera hacia adentro): borde de **juego** (verde), **días** (una barra por día), **estaciones de Brasil** (verano rojo, otoño ocre, invierno azul,
  primavera verde, con unos días de mezcla en cada cambio) y **meses** (alternados, con su nombre).
- **Cada día**: ámbar si hay tele, negro si es hoy, pálido si ya pasó, tono más cálido el fin de semana, barra violeta si tiene actividades.
- **Arranca en la semana** (7 días a lo ancho): cada día es una **barra de arriba a abajo = comienzo → final del día** (6:00 a 22:00, con rayitas en 8, 12, 16 y 20 h),
  con su franja de estación, franja de juego, número, día de la semana, 📺 y quién elige, y las **actividades como cartelitos ubicados según su hora**.
  Las que no tienen hora van arriba. Un día sin nada dice «libre».
- **Dos dedos** achican hasta ver el disco completo (y agrandan hasta ~24×); **un dedo** corre (de cerca, a lo largo del borde) o gira (con el disco entero, siguiendo al dedo).
  Botones para quien no haga el gesto: ‹ ›, Semana, Mes, Año, Hoy. En la computadora: rueda = zoom, Shift+rueda = correr.
- **Tocar una barra** (o un día del disco) la marca en azul y **abre abajo la lista de ese día**; debajo, «Lo que viene» y «Las que se agregaron».

## 2. Piezas
| Archivo | Qué es |
|---|---|
| `disco-1.js` | **Toda la cuenta y el dibujo** (devuelve HTML como texto). Sin DOM, sin red, sin idioma, sin estilos. Es lo que Timón importa. |
| `index.html` (`/* el disco del año */`) | Pega los datos (`discoEnt`), el idioma (`T`, `LOC`), los **gestos** (pointer events) y los estilos `.dsc-*`. |
| `sw.js`, `apk.yml`, `pages.yml` | `disco-1.js` está en los tres (regla del repo para todo archivo de código). |

### Contrato de `disco-1.js` (`VERSION = 'disco-1.0'`)
`entrada = { ini, n, hoy, sel, info(iso), corto(iso), mesCorto(iso), mesLargo(0..11), libre }` y `estado = { vd, sc }`.
- `info(iso) → { tele, elige, juego, acts:[{hora:'HH:MM'|'', titulo, fuente:'timon'|'aprobada'|'propuesta'}] }` — **es lo único que hay que adaptar en Timón**.
- `vd` = día que está en el centro, contado desde `ini` (con decimales; 0,5 = el primer día centrado). `sc` = zoom: 1 es el disco entero; desde `ZOOM_DISCO = 2` se dibujan los días uno por uno.
- Exporta: `ventanaAnio`, `estacionDe`, `geometria`, `escalaPara(días, g)`, `limitar`, `centrar`, `modoZoom`, `arrastrar`, `pellizcar`, `tocar` (qué día se tocó), `distribuir` (orden temporal), `htmlZoom`, `htmlGiro`, `transformGiro`, `sumar`, `diasEntre`.
- **Clases CSS que el anfitrión debe definir** (están en `index.html`, bloque «El disco del año»): `.dsc-g .dsc-r .dsc-d (.m0 .m1 .tele .hoy .pas .act) .dsc-sel .dsc-m .dsc-c (.fin .sel) .dsc-e .dsc-j(.si) .dsc-hd .dsc-n .dsc-l .dsc-v .dsc-t .dsc-h .dsc-k (.timon .aprobada .propuesta .v .dot) .dsc-lb`, y las variables `--mes0 --mes1 --coin --coin-ink --ok --ink --surface --accent`.

## 3. La geometría (para no volver a descubrirla)
- Caja del disco: `W × H` (en Casa de Puntos `aspect-ratio 1/1.2`, `max-height 76vh`). `R = min(W,H)/2 − 8`; `arc = 2πR/n` = px por día en el borde con zoom 1.
- **Vista de lejos** (`sc < 2`): se dibuja el disco una vez (anillos con `conic-gradient` + `mask: radial-gradient`; 365 barras como `div` rotados) y **sólo se cambia el `transform`** (`translateY((sc−1)R) scale(sc) rotate(−vd·K)`) mientras se gira o se pellizca. Barato.
- **Vista de cerca** (`sc ≥ 2`): **no se estira nada** (ver §5). Se dibujan sólo los días visibles, cada uno una barra de ancho real
  `w = 2π(Reff − h/2)/n − 3` y alto `h = min(H−16, 0.35·Reff)`, con `Reff = R·sc`, pegada al borde de arriba (`top: 8px`) y **girada alrededor del centro del disco**
  (`transform-origin: w/2 px, Reff px`; ángulo `(k + 0,5 − vd)·K`). Por eso los días se abren apenas como un abanico (≤ ~4° en la semana). Se re-dibujan en cada movimiento (≤ ~120 nodos).
- **Toque** (`tocar`): se invierte la transformación. De cerca: `índice = floor(θ/K + vd)` con `θ` el ángulo del punto respecto del centro `(W/2, 8+Reff)`; los días pueden salir del año del disco (siguen derecho).
- **Tres modos de ancho de barra**: `≥38 px` horizontal con texto (hora + título hasta 2 líneas), `22–38` cartelitos con el texto en vertical (`writing-mode`), `<22` puntitos de color ubicados por hora; `<12` ni número.

## 4. El orden dentro del día (`distribuir`)
Cada actividad con hora se ubica a `(min − 360)/960` del alto de la barra (6:00 → 22:00; antes o después se pega a la punta). Sin hora → arriba. Se ordenan por hora y se **empujan hacia abajo** si se pisan (3 px de aire); si no entran al fondo se
**empujan hacia arriba**. Nunca se superponen. Las rayitas de 8/12/16/20 h están en la misma posición en todas las barras, para comparar de un vistazo.

## 5. Lo que salió mal y por qué quedó así (leer antes de «simplificar»)
1. **Estirar con `transform: scale()` el disco entero borra el texto** (v. 2 del prototipo: números y letras gigantes y borrosos, las barras tapadas). Se pasó a **recalcular las posiciones a tamaño real**: el texto queda a 10–17 px nítido. No volver a escalar el disco para acercarse.
2. **Alto fijo de la barra**: con alto proporcional al radio (`0,145·Reff`) la barra de la semana medía ~430 px y no entraba en pantalla, y no había cómo desplazar hacia arriba. Ahora el alto es `min(H−16, 0,35·Reff)`: **la barra siempre se ve entera**.
3. **Ancho por el radio del medio** de la barra (no el de afuera): evita que se encimen abajo (donde los días están más juntos).
4. **Ventana del año móvil**: `ventanaAnio(hoy)` toma el 1-dic–30-nov que contiene a hoy (en 2027 el 1-dic pasa a un año de 366 días). Las estaciones son fijas (21-dic, 20-mar, 21-jun, 23-sep): aproximadas al día, a propósito.
5. **No hay dependencias nuevas** (ni librería de gestos ni de gráficos): pointer events + CSS. Pellizco con 2 punteros, `touch-action: none` en la caja, `setPointerCapture`. Respeta `prefers-reduced-motion` (no hay animaciones).
6. Los repintados por gestos se juntan con `requestAnimationFrame`. Un `render()` completo (llegó un dato) rearma la pestaña y vuelve a dibujar el disco con el estado guardado en `disco = { est, sel }`.

## 6. Datos que usa Casa de Puntos (`discoEnt`)
Tele y juego salen de `planTele` / `esDiaDeJuego` (`conector-1.js`); las actividades de `actividadesDelDia` (`agenda/timon` + `actividades/`). Los nombres de los chicos y las horas **no están en `disco-1.js`**.
Los textos van por `T()` (con su par en `PT`); los nombres de día y mes salen de `toLocaleDateString(LOC)`, sin diccionario propio.

## 7. Portarlo a Timón (lista de pasos)
1. Importar `disco-1.js` desde la dirección publicada de Casa de Puntos (Pages sirve con CORS abierto) **o** copiarlo versionado (`disco-1.js` → `disco-1.js` en `tiempos`) y que el banco compare que sean idénticos (como ya se hace con `conector-1.js`). Un cambio incompatible es `disco-2.js`.
2. Escribir `info(iso)` con los datos de Timón: `tele`/`juego` no existen allá → `{tele:false, juego:false}` (o, si se quiere, las franjas pueden representar otra cosa: **`tele` pinta el día de ámbar y `juego` el borde verde**; reasignarlas es cambiar sólo `info` y los textos de la leyenda); `acts` = las piezas de la agenda del día (`editorPieza`: tareas con hora, eventos, actividades, Casa Verde) con `fuente` para el color del cartelito (hoy: `timon` violeta, `aprobada` verde azulado, `propuesta` lila punteado: agregar clases para otras fuentes).
3. Copiar el bloque CSS `.dsc-*` y los gestos (`pointerdown/move/up`, `wheel`) de `index.html`; ahí no hay lógica de negocio. **Regla de Timón:** toda escritura va por `F`, y el SDK sólo se toca en `firebase-init.js`; el disco no escribe nada: el «＋ agregar» abre el editor de pieza que ya existe.
4. Ajustar `ventanaAnio` si Timón quiere otro corte del año (hoy 1-dic → 30-nov, el año escolar/agenda de los chicos), y `CAMBIOS`/`ESTACIONES` si el hemisferio o el país cambian (hoy: Brasil, hemisferio sur).
5. **Pizarra (Android)**: si algún día se quiere el disco en el widget, la cuenta de `tocar` y `distribuir` es la que hay que reescribir en Kotlin (`AgendaLogica.kt`); el dibujo no pasa. Si cambia la forma de una pieza de agenda, cambia `info`.
6. Cupos: no agrega lecturas ni escrituras (usa lo que la pantalla ya tiene en memoria).

## 8. Pruebas hechas (Chromium, Firebase simulado)
Semana (abre ahí y con el día de hoy centrado), pellizco/rueda hasta el disco entero, giro con un dedo, toque en el disco y en una barra (abre su lista), botones Semana/Mes/Año/Hoy, modos ES, PT y ES+PT, sin errores en consola. **No probado:** el pellizco con dos dedos reales en un celular (los punteros múltiples están implementados pero se probaron sólo con rueda y ratón) — mirar eso primero en el celular.
El prototipo exploratorio (artifact privado de Claude, «El año de Casa de Puntos») quedó como referencia visual de las versiones previas (grilla, línea, disco).
