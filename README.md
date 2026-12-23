# Casa de Puntos

App para que los chicos sumen puntos por tareas de la casa (juntar ropa sucia, tender, lavarse los dientes, cocinar, comer toda la comida...). Con 10 puntos canjean 30 minutos de videojuegos, y el canje lo confirma papá o mamá con un PIN.

- Una sola página (`index.html`), sin build.
- Cada tarea completada dispara animaciones, sonido y un efecto sorpresa distinto.
- Los puntos se guardan en el dispositivo y, si se ingresa un **código de familia**, se sincronizan entre celulares con Firebase (Firestore).

## Puesta en marcha

> Reglas actuales: **v6** (una sola sesión; calendario; «Empezar de cero»). Si el repo tiene una versión más nueva que la publicada, el panel avisa «reglas sin publicar».

1. Firebase `casapuntos-743e8`: Firestore creado y **Authentication → Email/contraseña** activado.
2. Publicar las reglas **v6**: el panel arma el texto con los UID (`proyectos/casapuntos`, solapa «La puerta»). Este repo guarda sólo la plantilla `firestore.rules`.
3. Publicar la página: GitHub Pages (Settings → Pages → rama `main`, carpeta raíz).
4. Crear las cuentas en Authentication y darles acceso desde la app (⚙ Papás → Cuentas con acceso): una por adulto y **una compartida para los chicos**.
5. La primera vez que entra un adulto, las actividades se cargan solas.

## Una sola sesión y el código de cuatro dígitos

- Alcanza **una cuenta para toda la casa**: la de Mauro u otra. Un adulto la inicia **una vez en cada dispositivo** y queda abierta. Después funciona como una app sin login.
- La primera vez, el dueño toca «Soy el dueño: activar mi cuenta». Si querés una cuenta aparte para la casa, se da de alta en ✏ Editar → «Cuentas con acceso».
- **Sin código**: ver todo, marcar tareas (también las que restan).
- **Con el código de papá y mamá**: abrir la auditoría, corregir y deshacer, editar actividades, premio y chicos, y canjear el premio.
- El código inicial es **1114**. Se cambia en ✏ Editar (el campo aparece vacío: el código no se muestra). En la base se guarda sólo una huella con sal.
- Cinco códigos incorrectos seguidos bloquean 30 segundos.

## El calendario de los chicos (📅)

**Tele.** Un día con tele y dos sin. Cada día de tele elige uno, en este orden: Yacko → Flor → Kala → Mauro. El primero es el jueves 3 de diciembre (elige Yacko); el 1 y el 2 son días sin tele. La pantalla muestra lo de hoy, los próximos nueve días y lo que pasó. Lo de hoy lo anota cualquiera (si se vio y quién eligió); corregir o anotar otro día pide el código.

**Actividades.** Los chicos tocan «Proponer una actividad» (qué, día, hora y para quién): queda **esperando a papá o mamá**. Con el código se aprueba, se cambia o se rechaza, y se le pueden poner puntos: ese día aparece entre las tareas del chico con una ⭐ y suma al hacerla. También se ven las actividades que vienen de la agenda de Timón (📅 Timón).

## Hecha entre los dos

Las actividades de la casa (limpiar, dejar la cocina impecable, ayudar a cocinar, cocinar para todos…) preguntan «¿Lo hiciste solo o con alguien?». Si la hicieron juntos, los puntos se reparten: cocinar para todos (2) da 1 a cada uno. Las **personales** no preguntan nunca: la higiene (dientes) y comer toda la comida. Cuál es personal se marca en ✏ Editar.

## Videojuegos día por medio

Se juega **un día sí y un día no**, desde el 1 de diciembre (el calendario lo marca con 🎮). El día de juego, si **los dos** llegaron a **10 puntos** canjean **30 minutos**; si llegaron a **20**, **1 hora** (con el código). El día sin juego siguen sumando y los puntos quedan para el día siguiente. Los niveles y los días se cambian en ✏ Editar.

Los últimos movimientos se ven en dos renglones: arriba el día y la hora, abajo la actividad con sus puntos; la ✕ de la derecha la deshace (con el código).

## Actualizaciones

La app se fija sola si hay una versión nueva (al abrirla, al volver a ella y cada 10 minutos). Si la hay, arriba aparece **«✨ Hay una versión nueva de Casa de Puntos — Actualizar»**: un toque y queda al día. Vale para la web y para la APK, que desde casapuntos-12 abre la página publicada (sin señal, usa la copia que trae adentro). Sólo hace falta instalar una APK nueva si cambia la parte de Android (permisos, avisos, pantalla de bloqueo).

**Actualizar no cierra la sesión** (desde casapuntos-13): la APK guarda en el teléfono una copia privada de la sesión de la cuenta de la casa y la vuelve a poner si la página la perdió (por ejemplo, al pasar de la copia sin señal a la publicada). Instalar una APK nueva encima conserva los datos de la app porque la firma es siempre la misma; **desinstalar sí borra la sesión** y hay que volver a entrar. «Salir» borra también la copia.

## Empezar de cero

Si un canje o una tarea extra se hicieron por fuera de la app, o simplemente quieren arrancar de nuevo: abrir la **Auditoría** (con el código) → **↺ Empezar de cero**. Se elige desde cuándo se cuenta: **desde hoy a las 0:00** (lo marcado hoy sigue valiendo) o **desde ahora**. La pantalla muestra cómo queda cada uno antes de confirmar. No se borra nada: queda anotado «↺ Empezamos de cero» en la lista de cada chico y se deshace con la ✕ (con el código).

## El contador de cada actividad

Cada tarjeta lleva en la esquina cuántas veces se marcó **hoy** esa actividad para ese chico: una actividad de **una vez** se marca con el **tic verde**; una de **cada vez** muestra el contador (**×1, ×2…**) y desde la tercera marca se pinta con un aviso, así se ve de un vistazo si alguna se marcó de más. Los descuentos llevan el contador en rojo. Si una actividad de una vez se marcó dos veces (por ejemplo desde dos celulares), el tic se cambia por el contador en alerta. Al corregir en la auditoría, el contador baja solo.

## Auditoría y correcciones

Debajo de los últimos movimientos de cada chico está la **Auditoría**, cerrada con candado: se abre con el código y se vuelve a cerrar sola a los 2 minutos: por día (hoy y los 6 anteriores) cuántas veces se marcó cada actividad y cuántos puntos suma. Si un chico marcó de más una actividad «cada vez», se toca **corregir**, se elige cuántas marcas quitar (la pantalla muestra cómo queda el saldo) y confirman. Cada marca quitada queda anotada como una corrección en el registro; no se borra nada.

## Desde Timón

En Timón, solapa **Chicos**, arriba de todo está la tarjeta **⭐ Casa de Puntos** (se entra una vez con la cuenta de la casa). Muestra, en vivo, los puntos de cada uno y lo que marcaron hoy, si hoy se juega y qué premio alcanzan, la tele de hoy y las **propuestas** de los chicos para aprobar (con puntos si se quiere) o no. Desde ahí también se les **manda una actividad** para un día, con o sin puntos. Y las actividades de los chicos que se cargan en la agenda de Timón **pasan solas** al calendario de su app (los próximos 14 días; se actualiza cada vez que se abre esa solapa).

Todo eso pasa por `conector-1.js`, el contrato de Casa de Puntos: la misma cuenta de puntos que usa la app.

## Instalar en el teléfono

**La APK (recomendada): se abre encima de la pantalla de bloqueo, sin desbloquear.**
Descargala desde https://github.com/maurogasta-crypto/casapuntos/releases/download/ultimo/CasaDePuntos.apk, tocala y aceptá «instalar apps de orígenes desconocidos».
Es la misma página del repo metida en una app nativa de `android/` (un WebView, sin build de JavaScript).

Cómo funciona sin desbloquear:
- La pantalla de puntos se muestra **encima** del bloqueo (`showWhenLocked`). El resto del teléfono y las demás apps siguen bloqueados.
- Si queda abierta cuando el teléfono se bloquea, al prender la pantalla sigue ahí, sin desbloquear.
- **No avisa nada** (Mauro, 23-dic-2026: molestaba mucho): ya no hay botón fijo en la barra ni avisos a las 9:00, 14:00 y 21:30 que la abrían sola. La app ni siquiera pide el permiso de notificaciones. Con la app cerrada y el teléfono bloqueado hay que desbloquear para abrirla.
- **Avisa si hay una app nueva** al abrirla (como mucho cada 6 horas): «Actualizar» baja la APK y se instala encima. Los cambios de la página llegan solos y no lo disparan.

Después de instalarla, una vez:
1. Abrila e iniciá la sesión de la casa (una sola vez).
2. Tocá «Permisos del teléfono» (al pie de la app). En Xiaomi/Redmi activá **Mostrar en pantalla de bloqueo**.
3. Probá: con la app abierta, bloqueá el teléfono y volvé a prender la pantalla.

Quien tenga el teléfono en la mano puede ver los puntos sin desbloquear. El PIN sigue protegiendo el canje y los cambios.

**Sin APK:** Android (Chrome): «Instalar en el teléfono» al pie de la app. iPhone (Safari): Compartir → Agregar a inicio. Esto NO se abre sobre el bloqueo.

### Cómo se arma la APK
Un flujo de GitHub Actions (`.github/workflows/apk.yml`) copia `index.html` y los íconos a `android/app/src/main/assets/`, compila y sube `CasaDePuntos.apk` al release **ultimo**. Corre solo cuando cambia la página o `android/`.
Para compilar a mano (Lubuntu, con Java 17 y el SDK de Android): copiar los archivos de la página a `android/app/src/main/assets/` y correr `./gradlew assembleDebug` dentro de `android/`.

**Firma:** todas las APK salen firmadas con la misma llave (alias `casapuntos`, huella SHA-256 `82:16:C4:E9:FB:CD:E5:B3:4A:2A:9F:26:E5:95:E8:05:50:D1:46:6F:39:C3:C7:A2:38:0A:F1:AA:81:8B:0A:F8`), así cada APK nueva se instala **encima** de la anterior y conserva la sesión y los permisos. La llave está en el repositorio (`android/firma/casapuntos.jks`) por decisión de Mauro: es una app familiar sin datos sensibles. El flujo verifica la huella y no publica una APK firmada con otra llave.

**Si al instalar dice «conflicto con un paquete»**: el teléfono tiene una Casa de Puntos firmada con otra llave (una de prueba de antes del 1-dic). Desinstalala una vez e instalá la del enlace; desde ahí las siguientes se instalan encima.

## Seguridad

- La configuración de Firebase del código es pública por diseño. El acceso a los datos lo controlan las reglas: sólo entra quien tenga la sesión iniciada.
- El código de cuatro dígitos es un **candado de la app, no una caja fuerte**: en la base hay sólo su huella, pero quien tenga la sesión iniciada y conocimientos técnicos podría saltearlo, porque las reglas no pueden verificar el código sin un servidor. Todo queda en el registro y un adulto lo corrige.
- Recomendado: limitar la clave de API a los dominios donde se publique, en Google Cloud Console → Credenciales.
