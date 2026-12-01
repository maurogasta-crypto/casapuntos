# Casa de Puntos

App para que los chicos sumen puntos por tareas de la casa (juntar ropa sucia, tender, lavarse los dientes, cocinar, comer toda la comida...). Con 10 puntos canjean 30 minutos de videojuegos, y el canje lo confirma papá o mamá con un PIN.

- Una sola página (`index.html`), sin build.
- Cada tarea completada dispara animaciones, sonido y un efecto sorpresa distinto.
- Los puntos se guardan en el dispositivo y, si se ingresa un **código de familia**, se sincronizan entre celulares con Firebase (Firestore).

## Puesta en marcha

1. En la consola de Firebase del proyecto `casapuntos-743e8`, crear la base **Firestore** si todavía no existe.
2. Publicar las reglas de `firestore.rules` (Firestore > Reglas, o `firebase deploy --only firestore:rules`).
3. Publicar la página: GitHub Pages (Settings > Pages > rama `main`, carpeta raíz) o `firebase deploy --only hosting`.
4. En cada celular, abrir la página e ingresar el mismo código de familia (mínimo 8 letras o números, difícil de adivinar).

## Seguridad

- La configuración de Firebase del código es pública por diseño. El acceso a los datos lo controlan las reglas de Firestore.
- Quien conozca el código de familia puede leer y modificar los datos. No lo compartas.
- El PIN inicial es `1234`. Cambialo desde ⚙ Papás. Se guarda junto con los datos, así que protege contra los chicos pero no contra alguien que sepa el código.
- Recomendado: en Google Cloud Console > Credenciales, limitar la clave de API a los dominios donde publiques la página.
