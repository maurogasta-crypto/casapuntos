import CoreBluetooth
import Foundation

/// El puente con Roli en iPad: igual que `Roli.java` de la APK. Su módulo dice «HC-06» pero es BLE (servicio FFE0, característica FFE1, 20 bytes por paquete).
/// La pantalla es mando.html del repo roli; acá sólo se busca, se conecta, se manda y se escucha. Todo en el hilo principal.
final class Roli: NSObject, Robot, CBCentralManagerDelegate, CBPeripheralDelegate {
    var cuenta: ((String, String) -> Void)?
    private static let ffe0 = CBUUID(string: "FFE0"), ffe1 = CBUUID(string: "FFE1")
    private static let buscarS = 12.0, conectarS = 12.0, entrePaquetesS = 0.03, sinAvisoS = 1.0

    private var central: CBCentralManager?      // nace al tocar «Conectar»: ahí el iPad pide el permiso
    private var quiere = false                  // tocaron «Conectar» y todavía no empezó a buscar
    private var aparato: CBPeripheral?, car: CBCharacteristic?
    private var cola: [Data] = [], escribiendo = false, listo = false
    private var plazo: Timer?, turno: Timer?

    func conectar() {
        soltar()
        quiere = true
        if let c = central { centralManagerDidUpdateState(c) } else {
            central = CBCentralManager(delegate: self, queue: .main, options: [CBCentralManagerOptionShowPowerAlertKey: true])
        }
    }

    func centralManagerDidUpdateState(_ c: CBCentralManager) {
        if c.state != .poweredOn, aparato != nil { soltar(); cuenta?("cortado", "Se apagó el Bluetooth.") }
        guard quiere else { return }
        switch c.state {
        case .poweredOn: quiere = false; buscar(c)
        case .poweredOff: quiere = false; cuenta?("error", "El Bluetooth está apagado: prendelo y tocá «Conectar».")
        case .unauthorized: quiere = false; cuenta?("error", "Sin permiso de Bluetooth no puedo hablar con Roli. Se da en Ajustes → Casa de Puntos → Bluetooth.")
        case .unsupported: quiere = false; cuenta?("error", "Este aparato no tiene Bluetooth.")
        default: break   // todavía arrancando: avisa solo cuando esté
        }
    }

    private func buscar(_ c: CBCentralManager) {
        cuenta?("estado", "Buscando a Roli…")
        c.scanForPeripherals(withServices: nil)
        plazo = esperar(Self.buscarS) { [weak self] in
            self?.soltar(); self?.cuenta?("error", "No encuentro a Roli. ¿Está prendido? ¿La laptop y el teléfono están desconectados de él?")
        }
    }

    static func esRoli(nombre: String?, servicios: [CBUUID]) -> Bool {
        servicios.contains(ffe0) || (nombre.map { $0.hasPrefix("HC-0") || $0.hasPrefix("Roli") } ?? false)
    }

    func centralManager(_ c: CBCentralManager, didDiscover p: CBPeripheral, advertisementData d: [String: Any], rssi: NSNumber) {
        guard aparato == nil, Self.esRoli(nombre: d[CBAdvertisementDataLocalNameKey] as? String ?? p.name, servicios: d[CBAdvertisementDataServiceUUIDsKey] as? [CBUUID] ?? []) else { return }
        c.stopScan()
        plazo?.invalidate()
        aparato = p
        p.delegate = self
        cuenta?("estado", "Conectando…")
        plazo = esperar(Self.conectarS) { [weak self] in self?.noContesta() }
        c.connect(p)
    }
    private func noContesta() { soltar(); cuenta?("error", "Lo encontré pero no contestó. Apagá y prendé a Roli, y probá de nuevo.") }

    func centralManager(_ c: CBCentralManager, didConnect p: CBPeripheral) { if p == aparato { p.discoverServices([Self.ffe0]) } }
    func centralManager(_ c: CBCentralManager, didFailToConnect p: CBPeripheral, error: Error?) { if p == aparato { noContesta() } }
    func centralManager(_ c: CBCentralManager, didDisconnectPeripheral p: CBPeripheral, error: Error?) {
        guard p == aparato else { return }
        soltar(); cuenta?("cortado", "Se cortó la conexión con Roli. Tocá «Conectar».")
    }

    func peripheral(_ p: CBPeripheral, didDiscoverServices error: Error?) {
        guard p == aparato else { return }
        guard let s = p.services?.first(where: { $0.uuid == Self.ffe0 }) else { return noEs() }
        p.discoverCharacteristics([Self.ffe1], for: s)
    }
    func peripheral(_ p: CBPeripheral, didDiscoverCharacteristicsFor s: CBService, error: Error?) {
        guard p == aparato else { return }
        guard let c = s.characteristics?.first(where: { $0.uuid == Self.ffe1 }) else { return noEs() }
        car = c
        p.setNotifyValue(true, for: c)
    }
    private func noEs() { soltar(); cuenta?("error", "Ese aparato no es Roli.") }

    func peripheral(_ p: CBPeripheral, didUpdateNotificationStateFor c: CBCharacteristic, error: Error?) {
        guard p == aparato, !listo else { return }
        if error != nil { return noContesta() }
        plazo?.invalidate(); plazo = nil
        listo = true
        cuenta?("conectado", "")
    }
    func peripheral(_ p: CBPeripheral, didUpdateValueFor c: CBCharacteristic, error: Error?) {
        guard p == aparato, let v = c.value, let t = String(data: v, encoding: .isoLatin1) else { return }
        cuenta?("dato", t)
    }

    // ── Mandar: de a 20 bytes, con un respiro entre paquetes ──
    static func paquetes(_ t: String) -> [Data] {
        guard t.count <= 200, let b = t.data(using: .ascii, allowLossyConversion: true) else { return [] }
        return stride(from: 0, to: b.count, by: 20).map { b.subdata(in: $0..<min(b.count, $0 + 20)) }
    }
    func enviar(_ t: String) {
        guard listo else { return }
        cola += Self.paquetes(t)
        if !escribiendo { escribirUno() }
    }
    private func escribirUno() {
        escribiendo = false
        guard let p = aparato, let c = car, listo, !cola.isEmpty else { return }
        escribiendo = true
        if c.properties.contains(.writeWithoutResponse) {
            if p.canSendWriteWithoutResponse { p.writeValue(cola.removeFirst(), for: c, type: .withoutResponse) }   // ocupado: se reintenta el mismo
            seguir(en: Self.entrePaquetesS)
        } else {
            p.writeValue(cola.removeFirst(), for: c, type: .withResponse)
            seguir(en: Self.sinAvisoS)   // si no avisa que salió, se sigue igual
        }
    }
    func peripheral(_ p: CBPeripheral, didWriteValueFor c: CBCharacteristic, error: Error?) { if p == aparato, escribiendo { seguir(en: Self.entrePaquetesS) } }
    private func seguir(en s: Double) { turno?.invalidate(); turno = esperar(s) { [weak self] in self?.escribirUno() } }

    private func esperar(_ s: Double, _ f: @escaping () -> Void) -> Timer {
        let t = Timer(timeInterval: s, repeats: false) { _ in f() }
        RunLoop.main.add(t, forMode: .common)   // también mientras un dedo arrastra
        return t
    }

    /// La app dejó de verse: que Roli no siga andando solo. Tira lo que faltaba mandar.
    func frenar() { guard listo else { return }; cola.removeAll(); enviar("parar\n") }

    func cerrar() { quiere = false; soltar() }
    private func soltar() {
        plazo?.invalidate(); plazo = nil
        turno?.invalidate(); turno = nil
        cola.removeAll(); escribiendo = false; listo = false; car = nil
        let p = aparato; aparato = nil
        guard let c = central, c.state == .poweredOn else { return }
        if c.isScanning { c.stopScan() }
        if let p = p { c.cancelPeripheralConnection(p) }
    }
}
