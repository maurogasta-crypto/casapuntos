# Casa de Puntos en el iPad

La misma página publicada de siempre (los cambios llegan sin reinstalar) más lo que Safari no deja: **el Bluetooth de Roli**. Hecha en Swift, sin dependencias.

- `App/Puente.swift`: el `window.CasaNativa` que ven las páginas. **Es una copia del de Android** (`MainActivity.java` → `Puente` y `esNuestra`): si cambia uno, cambia el otro.
- `App/Roli.swift`: el Bluetooth (igual que `Roli.java`). `App/Pantalla.swift`: la ventana, la voz en portugués, la cámara de la ficha y los carteles.
- `Pruebas/`: abre las páginas publicadas en un iPad simulado y maneja un Roli de mentira por el puente. El simulador no tiene Bluetooth: la conexión real sólo se prueba con un iPad.
- `project.yml`: el proyecto se arma con XcodeGen. Se compila en GitHub (`.github/workflows/ipad.yml`, sin Mac y sin secretos) y queda en el release `ultimo`: `CasaDePuntos.ipa` (**sin firmar**) y `fuente.json` (lo que lee SideStore para avisar de una versión nueva).

## Instalarla con Lubuntu (una vez)

Pide una cuenta de Apple: conviene una aparte. La contraseña se escribe en iloader y en SideStore, nunca en un chat ni en este repositorio. Pasos de la guía oficial: https://docs.sidestore.io/docs/installation/install

1. En el iPad (con código de desbloqueo): instalar **LocalDevVPN** de la App Store, abrirla y tocar Conectar.
2. En la laptop: `sudo apt install usbmuxd` e instalar el `.deb` de **iloader** (sólo de https://iloader.app o https://github.com/nab138/iloader/releases).
3. Conectar el iPad por cable, desbloquearlo y aceptar «Confiar». En iloader: entrar con la cuenta de Apple e instalar **SideStore**.
4. En el iPad: Ajustes → General → VPN y gestión de dispositivos → tocar esa cuenta → Confiar (puede reiniciarse). Después, Ajustes → Privacidad y seguridad → abajo de todo → **Modo de desarrollador** (se reinicia).
5. Prender LocalDevVPN, abrir **SideStore**, entrar con la misma cuenta y en «My Apps» tocar «7 DAYS» al lado de SideStore: con eso queda terminado. En «Sources» agregar:
   `https://github.com/maurogasta-crypto/casapuntos/releases/download/ultimo/fuente.json`
6. Instalar **Casa de Puntos** desde ahí. La primera vez que se toca «Conectar» en el mando, el iPad pide permiso de Bluetooth.

**Con una cuenta gratuita la firma vence a los 7 días.** Se renueva en SideStore → «My Apps» → tocar los días que quedan, con wifi y LocalDevVPN prendida, sin la laptop. Con la suscripción de desarrollador se pasa a TestFlight y esto no hace falta.
