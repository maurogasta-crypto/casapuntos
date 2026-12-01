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

## Instalar en el teléfono

Android (Chrome): botón «Instalar en el teléfono» al pie de la app, o menú ⋮ → Instalar app. iPhone (Safari): Compartir → Agregar a inicio.

## Seguridad

- La configuración de Firebase del código es pública por diseño. El acceso a los datos lo controlan las reglas.
- Los chicos no leen el PIN y no pueden descontar, entregar premios ni deshacer (lo impiden las reglas, no sólo la pantalla). Con conocimientos técnicos podrían anotarse tareas de más: queda todo en el registro y un adulto lo deshace.
- Recomendado: limitar la clave de API a los dominios donde se publique, en Google Cloud Console → Credenciales.
