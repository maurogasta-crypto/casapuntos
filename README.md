# Casa de Puntos

App para que los chicos sumen puntos por tareas de la casa (juntar ropa sucia, tender, lavarse los dientes, cocinar, comer toda la comida...). Con 10 puntos canjean 30 minutos de videojuegos, y el canje lo confirma papá o mamá con un PIN.

- Una sola página (`index.html`), sin build.
- Cada tarea completada dispara animaciones, sonido y un efecto sorpresa distinto.
- Los puntos se guardan en el dispositivo y, si se ingresa un **código de familia**, se sincronizan entre celulares con Firebase (Firestore).

## Puesta en marcha

> Reglas actuales: **v3** (los chicos también anotan lo que resta). Si el repo tiene una versión más nueva que la publicada, el panel avisa «reglas sin publicar».

1. Firebase `casapuntos-743e8`: Firestore creado y **Authentication → Email/contraseña** activado.
2. Publicar las reglas **v3**: el panel arma el texto con los UID (`proyectos/casapuntos`, solapa «La puerta»). Este repo guarda sólo la plantilla `firestore.rules`.
3. Publicar la página: GitHub Pages (Settings → Pages → rama `main`, carpeta raíz).
4. Crear las cuentas en Authentication y darles acceso desde la app (⚙ Papás → Cuentas con acceso): una por adulto y **una compartida para los chicos**.
5. La primera vez que entra un adulto, las actividades se cargan solas.

## Cuentas y accesos

- **Dueño (Mauro):** entra y toca «Soy el dueño: activar mi cuenta». Desde ⚙ Papás da de alta a las demás.
- **Adultos** (rol `padre`): ven y anotan por cualquiera de los chicos, descuentan, entregan el premio con PIN, deshacen y configuran.
- **Chicos** (rol `ninos`, una cuenta para los dos): cada chico elige «¿Quién sos?», anota lo que hizo y, al llegar a 10, pide el premio. Los adultos reciben el aviso en vivo.

## Auditoría y correcciones

Los adultos ven, debajo de los últimos movimientos de cada chico, la **Auditoría**: por día (hoy y los 6 anteriores) cuántas veces se marcó cada actividad y cuántos puntos suma. Si un chico marcó de más una actividad «cada vez», tocan **corregir**, ingresan el código, eligen cuántas marcas quitar (la pantalla muestra cómo queda el saldo) y confirman. Cada marca quitada queda anotada como una corrección en el registro; no se borra nada.

## Instalar en el teléfono

**La APK (recomendada): se abre encima de la pantalla de bloqueo, sin desbloquear.**
Descargala desde https://github.com/maurogasta-crypto/casapuntos/releases/download/ultimo/CasaDePuntos.apk, tocala y aceptá «instalar apps de orígenes desconocidos».
Es la misma página del repo metida en una app nativa de `android/` (un WebView, sin build de JavaScript).

Cómo funciona sin desbloquear:
- La pantalla de puntos se muestra **encima** del bloqueo (`showWhenLocked`). El resto del teléfono y las demás apps siguen bloqueados.
- **Avisos que la abren solos** a las 9:00, 14:00 y 21:30 (después de comer y antes de dormir; las horas están en `Avisos.java`).
- **Botón fijo** «Anotar tarea» en las notificaciones del bloqueo. En Android 12 o más abre sin desbloquear; en Android 10 u 11 el sistema pide desbloquear al tocarlo (por eso los avisos).

Después de instalarla, una vez:
1. Abrila y aceptá las notificaciones.
2. Tocá «Permisos del teléfono» (al pie de la app). En Xiaomi/Redmi activá **Mostrar en pantalla de bloqueo** e **Inicio automático**; en cualquier teléfono: ahorro de batería → «Sin restricciones» y, en Android 14, permitir **notificaciones de pantalla completa**.
3. Probá: bloqueá el teléfono y esperá un aviso, o tocá el botón fijo.

Quien tenga el teléfono en la mano puede ver los puntos sin desbloquear. El PIN sigue protegiendo el canje y los cambios.

**Sin APK:** Android (Chrome): «Instalar en el teléfono» al pie de la app. iPhone (Safari): Compartir → Agregar a inicio. Esto NO se abre sobre el bloqueo.

### Cómo se arma la APK
Un flujo de GitHub Actions (`.github/workflows/apk.yml`) copia `index.html` y los íconos a `android/app/src/main/assets/`, compila y sube `CasaDePuntos.apk` al release **ultimo**. Corre solo cuando cambia la página o `android/`.
Para compilar a mano (Lubuntu, con Java 17 y el SDK de Android): copiar los archivos de la página a `android/app/src/main/assets/` y correr `./gradlew assembleDebug` dentro de `android/`.

**Firma:** sin secretos, la APK sale con clave de depuración y para instalar una nueva hay que **desinstalar la anterior**. Para poder instalar encima, cargar en GitHub (Settings → Secrets) `FIRMA_JKS` (el keystore en base64 con alias `casapuntos`), `FIRMA_STORE_PASS` y `FIRMA_KEY_PASS`. El keystore no se sube nunca al repo: se guarda en el gestor de contraseñas y en la bóveda del panel.

## Seguridad

- La configuración de Firebase del código es pública por diseño. El acceso a los datos lo controlan las reglas.
- Los chicos no leen el PIN y no pueden descontar, entregar premios ni deshacer (lo impiden las reglas, no sólo la pantalla). Con conocimientos técnicos podrían anotarse tareas de más: queda todo en el registro y un adulto lo deshace.
- Recomendado: limitar la clave de API a los dominios donde se publique, en Google Cloud Console → Credenciales.
