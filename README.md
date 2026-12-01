# Casa de Puntos

App para que los chicos sumen puntos por tareas de la casa (juntar ropa sucia, tender, lavarse los dientes, cocinar, comer toda la comida...). Con 10 puntos canjean 30 minutos de videojuegos, y el canje lo confirma papá o mamá con un PIN.

- Una sola página (`index.html`), sin build.
- Cada tarea completada dispara animaciones, sonido y un efecto sorpresa distinto.
- Los puntos se guardan en el dispositivo y, si se ingresa un **código de familia**, se sincronizan entre celulares con Firebase (Firestore).

## Puesta en marcha

1. Firebase `casapuntos-743e8`: crear la base **Firestore** y activar **Authentication → Email/contraseña**.
2. Publicar las reglas: el panel arma el texto con los UID (`proyectos/casapuntos`, solapa «La puerta»). Este repo guarda sólo la plantilla `firestore.rules`.
3. Publicar la página: GitHub Pages (Settings → Pages → rama `main`, carpeta raíz).
4. En cada celular: abrir la página y tocar **Entrar para compartir** con la cuenta propia. Sin sesión, la app funciona igual en ese dispositivo.

## Cuentas

- Mauro y el agente entran por UID (están en las reglas publicadas, no en este repo).
- Otra persona entra con su cuenta de Authentication **más** una ficha activa en `usuarios/<uid>` (`activo: true`) que crea Mauro.

## Seguridad

- La configuración de Firebase del código es pública por diseño. El acceso a los datos lo controlan las reglas.
- El PIN de los adultos se guarda dentro de los datos: protege el canje frente a los chicos, no frente a alguien con acceso a la base.
- Recomendado: limitar la clave de API a los dominios donde se publique, en Google Cloud Console → Credenciales.
