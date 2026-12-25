# Casa de Puntos en el iPad

La misma página publicada de siempre (los cambios llegan sin reinstalar) más lo que Safari no deja: **el Bluetooth de Roli**. Hecha en Swift, sin dependencias.

- `App/Puente.swift`: el `window.CasaNativa` que ven las páginas. **Es una copia del de Android** (`MainActivity.java` → `Puente` y `esNuestra`): si cambia uno, cambia el otro.
- `App/Roli.swift`: el Bluetooth (igual que `Roli.java`). `App/Pantalla.swift`: la ventana, la voz en portugués, la cámara de la ficha y los carteles.
- `Pruebas/`: abre las páginas publicadas en un iPad simulado y maneja un Roli de mentira por el puente. El simulador no tiene Bluetooth: la conexión real sólo se prueba con un iPad.
- `project.yml`: el proyecto se arma con XcodeGen. Se compila en GitHub (`.github/workflows/ipad.yml`, sin Mac y sin secretos) y queda en el release `ultimo`: `CasaDePuntos.ipa` (**sin firmar**) y `fuente.json` (lo que lee SideStore para avisar de una versión nueva).

## Instalarla con Lubuntu, por cable

Pide una cuenta de Apple: conviene una aparte. La contraseña se escribe sólo en iloader, nunca en un chat ni en este repositorio. En el iPad no se cambia de cuenta.

1. En la laptop: `sudo apt install usbmuxd` e instalar el `.deb` de **iloader** (sólo de https://iloader.app o https://github.com/nab138/iloader/releases).
2. Bajar la app: https://github.com/maurogasta-crypto/casapuntos/releases/download/ultimo/CasaDePuntos.ipa
3. Conectar el iPad por cable, desbloquearlo y aceptar «Confiar». En iloader: entrar con la cuenta de Apple, elegir el iPad, **Import IPA** y elegir `CasaDePuntos.ipa`.
4. En el iPad: General → VPN y gestión de dispositivos → esa cuenta → Confiar. Después, Privacidad y seguridad → abajo de todo → **Modo de desarrollador** (se reinicia).
5. Abrir **Casa de Puntos**. La primera vez que se toca «Conectar» en el mando, el iPad pide permiso de Bluetooth.

**Con una cuenta gratuita la firma vence a los 7 días:** se repite el paso 3, encima y sin borrar la app. Con la suscripción de desarrollador se pasa a TestFlight y esto no hace falta.

**SideStore** (renovar en el iPad, sin cable) necesita la app LocalDevVPN, y Apple la sacó de la App Store (visto el 25-dic-2026: sólo la vuelve a bajar quien ya la tenía). `fuente.json` queda publicado por si vuelve.
