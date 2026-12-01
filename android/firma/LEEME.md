# La llave de firma de la APK (pública a propósito)

`casapuntos.jks` firma todas las APK de Casa de Puntos (alias `casapuntos`, contraseña `casapuntos2026` para el almacén y la clave;
huella SHA-256 `82:16:C4:E9:FB:CD:E5:B3:4A:2A:9F:26:E5:95:E8:05:50:D1:46:6F:39:C3:C7:A2:38:0A:F1:AA:81:8B:0A:F8`, válida hasta 2054).

**Está en el repositorio por decisión de Mauro (1-dic-2026: «Subí la llave al repositorio»)**: es una app familiar sin datos sensibles
ni permisos extraordinarios, y con la llave acá el flujo `apk.yml` firma siempre igual sin cargar secretos. Así cada APK nueva se
instala ENCIMA de la anterior y no se pierden la sesión ni los permisos.

Lo que implica: cualquiera que lea este repositorio puede firmar una APK que Android tome como «Casa de Puntos». Sólo afecta a quien
instale a mano un archivo que no salió del release `ultimo`. **Es una excepción a la regla del ecosistema** («ningún valor de una
credencial entra a un repositorio»): no se copia a otros proyectos.

Copia también en Firestore `hogar/firma` (sólo cuentas con sesión). No se cambia la llave: con otra, hay que desinstalar en cada teléfono.
