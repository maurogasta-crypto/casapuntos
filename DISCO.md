# El disco del año — diseño, decisiones y cómo portarlo a Timón

> Casa de Puntos (casapuntos-27 y 28, 7-dic-2026). Pedido de Mauro: «una visualización del año entero con todos los días […] que arranque con un zoom que
> visualice la semana y que se pueda agrandar o achicar con dos dedos y correr para un lado y para el otro con un dedo solo»; después, «que no sea
> una línea, que sea un disco, y que se muestren en colores los cambios de estación para Brasil»; y por último: «que la barra del día se pueda ver
> completamente […] con espacios para las actividades ordenados en un criterio temporal desde arriba (inicio del día) hasta abajo (final del día)
> […] y al tocar la barra se desarrolla abajo la lista con más detalles. **Lo vamos a implementar también en Timón: que todo quede documentado.**»

## 1. Qué es (lo que ve el usuario)
- **Una sola pantalla** (casapuntos-28): desaparecieron las subpestañas «Tele y juego» y «Actividades»; todo vive en 📅 → 🌀 Año: el disco, la lista del día, «Lo que viene», «Las que se agregaron» (con revisar/cambiar y el contador de propuestas), proponer y la tarjeta de la tele de hoy con sus próximos días y lo que pasó.
- **Un disco**: el año va del 1-dic al 30-nov (365 o 366 días) dando la vuelta, con el día 1 arriba y sentido horario.
- **De lejos** (disco entero), de afuera hacia adentro: borde de **juego** (verde), **días** (una barra por día), **estaciones de Brasil** (verano rojo, otoño ocre, invierno azul,
  primavera verde, con unos días de mezcla en cada cambio) y **meses** (alternados, con su nombre). Día con tele = ámbar, hoy = oscuro, pasado = pálido, violeta = tiene actividades.
- **De cerca se mira el CUARTO DERECHO del disco** (las 3 en punto; Mauro, 7-dic, corrigiéndose a sí mismo: «quizás el cuarto que hay que mirar es el derecho, para tener el orden
  habitual: los primeros días arriba y los siguientes bajan»). Ahí cada día es un **renglón horizontal** que sale del borde derecho hacia el centro: a la izquierda su encabezado
  (número, día de la semana, 📺 y quién elige), después la **línea del día de izquierda a derecha = comienzo → final (6:00 a 22:00, con rayitas en 8, 12, 16 y 20 h)** con las
  actividades como cartelitos de texto horizontal puestos según su hora, y en el borde derecho las franjas de juego (verde) y de estación. Un día sin nada dice «libre».
  Cuando hay mucha carga en un día los cartelitos van a otro carril y, si no entran, **se solapan** (queda encima el de hora más tardía); la lista de abajo siempre los trae todos.
- **Arranca en la semana** (7 renglones), centrada en hoy. **Dos dedos** achican hasta ver el disco completo (y agrandan hasta ~40×); **un dedo** corre (de cerca, hacia arriba/abajo
  como una lista) o gira (con el disco entero, siguiendo al dedo). Botones: ‹ ›, Semana, Mes (~20 días), Año, Hoy. Computadora: rueda = zoom, Shift+rueda = correr.
- **Tocar un renglón** (o un día del disco) lo marca en azul y **abre abajo la lista de ese día** (con «＋ Proponer para este día», revisar/cambiar).

## 2. Piezas
| Archivo | Qué es |
|---|---|
| `disco-1.js` | **Toda la cuenta y el dibujo** (devuelve HTML como texto). Sin DOM, sin red, sin idioma, sin estilos. Es lo que Timón importa. |
| `index.html` (`/* el disco del año */`) | Pega los datos (`discoEnt`), el idioma (`T`, `LOC`), los **gestos** (pointer events) y los estilos `.dsc-*`. |
| `sw.js`, `apk.yml`, `pages.yml` | `disco-1.js` está en los tres (regla del repo para todo archivo de código). |

### Contrato de `disco-1.js` (`VERSION = 'disco-1.1'`)
`entrada = { ini, n, hoy, sel, info(iso), corto(iso), mesCorto(iso), mesLargo(0..11), libre }` y `estado = { vd, sc }`.
- `info(iso) → { tele, elige, juego, acts:[{hora:'HH:MM'|'', titulo, fuente:'timon'|'aprobada'|'propuesta'}] }` — **es lo único que hay que adaptar en Timón**.
- `vd` = día que está en el centro, contado desde `ini` (con decimales; 0,5 = el primer día centrado). `sc` = zoom: 1 es el disco entero; desde `ZOOM_DISCO = 2` se dibujan los días uno por uno.
- Exporta: `ventanaAnio`, `estacionDe`, `geometria`, `escalaPara(días, g)`, `limitar`, `centrar`, `modoZoom`, `arrastrar`, `pellizcar`, `tocar` (qué día se tocó), `distribuir` (orden temporal), `htmlZoom`, `htmlGiro`, `transformGiro`, `sumar`, `diasEntre`.
- **Clases CSS que el anfitrión debe definir** (están en `index.html`, bloque «El disco del año»): `.dsc-g .dsc-r .dsc-d (.m0 .m1 .tele .hoy .pas .act) .dsc-sel .dsc-m .dsc-c (.fin .sel) .dsc-e .dsc-j(.si) .dsc-hd .dsc-n .dsc-l .dsc-v .dsc-t .dsc-h .dsc-k (.timon .aprobada .propuesta .dot .brr) .dsc-lb`, y las variables `--mes0 --mes1 --coin --coin-ink --ok --ink --surface --accent`.

## 3. La geometría (para no volver a descubrirla)
- Caja del disco: `W × H` (`aspect-ratio 1/1.3`, `max-height 78vh`). `R = min(W,H)/2 − 8`; centro `(W/2, H/2)`; `arc = 2πR/n` = px por día en el borde con zoom 1. **El borde derecho del disco está en `x = W − 8` tanto de lejos como de cerca**: el paso de una vista a otra no salta.
- `vd` = día que queda en el centro, contado desde `ini` (0,5 = el primer día centrado). **Ese día siempre queda a las 3 en punto**: de lejos con `rotate(90 − vd·K)` (+ `translateX(−(sc−1)R)` para que el borde derecho no se mueva al acercar).
- **Vista de lejos** (`sc < 2`): se dibuja una vez (anillos con `conic-gradient` + `mask: radial-gradient`; 365 barras como `div` rotados) y **sólo se cambia el `transform`** mientras se gira o se pellizca.
- **Vista de cerca** (`sc ≥ 2`): **no se estira nada** (§5). Con `Reff = R·sc`, cada día es un renglón de largo `depth = min(W−16, 0,35·Reff)` y alto `rh = 2π(Reff − depth/2)/n − 3`, con su borde derecho en `x = W−8`, **girado alrededor del centro del disco**
  (`transform-origin: (depth − Reff) px, rh/2`; ángulo `(k + 0,5 − vd)·K`, horario: baja). Por eso los renglones se abren apenas como un abanico (se nota con zoom medio). Se re-dibujan en cada movimiento (≤ ~120 nodos).
- **Toque** (`tocar`): se invierte la transformación; de cerca `índice = floor((θ − 90°)/K + vd)` con `θ` el ángulo desde el centro `(W−8−Reff, H/2)`; los días pueden salir del año del disco (siguen derecho).
- **Cuatro tamaños de renglón** (`rh`): `≥40` grande (encabezado de 60 px, cartelitos de 22 px con «hora título»), `22–40` mediano (encabezado de 46, cartelitos de 17), `12–22` chico (sólo el número y barritas de color según la hora), `<12` puntitos.
- **Escala**: `escalaPara(días, g) = H / (días · arc)`; Semana = 7, Mes = 20.

## 4. El orden dentro del día (`distribuir`)
Cada actividad con hora se ubica a `(min − 360)/960` del ancho de la línea (6:00 → 22:00; antes o después se pega a la punta; sin hora → al comienzo), con un ancho estimado por el largo del texto.
Se ordenan por hora y se reparten en **carriles** (`floor((rh − 4)/(alto + 2))`, 2 en un renglón grande): cada una va al primer carril libre; si ninguno lo está **se solapa** parcialmente con la anterior.
Las rayitas de 8/12/16/20 h están en el mismo lugar en todos los renglones, para comparar de un vistazo.

## 5. Lo que salió mal y por qué quedó así (leer antes de «simplificar»)
1. **Estirar con `transform: scale()` el disco entero borra el texto** (v. 2 del prototipo: números y letras gigantes y borrosos, las barras tapadas). Se pasó a **recalcular las posiciones a tamaño real**: el texto queda a 10–17 px nítido. No volver a escalar el disco para acercarse.
2. **El día tiene que verse entero**: con largo proporcional al radio (`0,145·Reff`) la barra medía ~430 px y no entraba en pantalla. Ahora el largo es `min(W−16, 0,35·Reff)`. Y la **orientación**: primero los días eran columnas verticales (texto vertical, poco lugar); Mauro pidió texto horizontal y se pasó a renglones mirando el cuarto derecho del disco (los primeros días arriba, los siguientes abajo). Lo vertical no se vuelve a usar.
3. **Alto del renglón por el radio del medio** (no el del borde): evita que se encimen del lado del centro, donde los días están más juntos.
7. **Un nombre de clase de la app puede pisar al disco**: se llamó `bar` a las barritas y `.bar{position:relative}` de la barra de progreso las rompió. Las clases del disco empiezan todas con `dsc-`.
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
Semana (abre ahí, con renglones horizontales y el día de hoy centrado), pellizco/rueda hasta el disco entero, giro con un dedo, toque en el disco y en una barra (abre su lista), botones Semana/Mes/Año/Hoy, modos ES, PT y ES+PT, sin errores en consola. **No probado:** el pellizco con dos dedos reales en un celular (los punteros múltiples están implementados pero se probaron sólo con rueda y ratón) — mirar eso primero en el celular.
El prototipo exploratorio (artifact privado de Claude, «El año de Casa de Puntos») quedó como referencia visual de las versiones previas (grilla, línea, disco).


## casapuntos-29: `peli`
`info(iso)` puede traer `peli: 'texto'` (lo que eligen ver ese día de tele). `htmlZoom` lo dibuja como un cartelito más («🎬 texto», clase `tele`, fuente `'tele'`, sin hora) al principio de `acts`. En Timón: pasar la nota del día de tele en `peli`.
