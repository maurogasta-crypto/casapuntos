import CoreBluetooth
import WebKit
import XCTest
@testable import CasaDePuntos

/// Un Roli de mentira: contesta como el programa del robot, para probar la página PUBLICADA del mando dentro de la app.
final class RoliDeMentira: Robot {
    var cuenta: ((String, String) -> Void)?
    var recibido: [String] = [], frenos = 0, cierres = 0
    func conectar() { cuenta?("estado", "Buscando a Roli…"); DispatchQueue.main.async { self.cuenta?("conectado", "") } }
    func enviar(_ t: String) { recibido.append(t); if t == "hola\n" { cuenta?("dato", "Hola! Soy"); cuenta?("dato", " Roli \"el robot\"\r\n") } }
    func frenar() { frenos += 1 }
    func cerrar() { cierres += 1 }
}

final class Pruebas: XCTestCase {
    func testDirecciones() {
        for (u, si) in [("https://maurogasta-crypto.github.io/casapuntos/", true), ("https://maurogasta-crypto.github.io/roli/mando.html#preparar", true), ("https://maurogasta-crypto.github.io/roli/cubo.html", true),
                        ("https://maurogasta-crypto.github.io/roli/padres.html", false), ("https://maurogasta-crypto.github.io/casapuntosx", false), ("http://maurogasta-crypto.github.io/casapuntos/", false),
                        ("https://ejemplo.com/casapuntos/", false)] { XCTAssertEqual(Puente.esNuestra(URL(string: u)), si, u) }
    }
    func testPaquetes() {
        let t = "calibrar ruedas 123 456 789 abc\n", p = Roli.paquetes(t)
        XCTAssertEqual(p.map(\.count), [20, 12])
        XCTAssertEqual(String(data: p.reduce(Data(), +), encoding: .ascii), t)
        XCTAssertTrue(Roli.paquetes(String(repeating: "a", count: 201)).isEmpty)
    }
    func testQuienEsRoli() {
        XCTAssertTrue(Roli.esRoli(nombre: "HC-06", servicios: []))
        XCTAssertTrue(Roli.esRoli(nombre: nil, servicios: [CBUUID(string: "FFE0")]))
        XCTAssertFalse(Roli.esRoli(nombre: "Auriculares", servicios: [CBUUID(string: "180F")]))
    }

    // Con el aviso de siempre y no con la versión `async`, que se cierra de golpe si el resultado es nulo.
    @MainActor private func js(_ w: WKWebView, _ s: String) async -> Any? {
        await withCheckedContinuation { c in w.evaluateJavaScript(s) { v, _ in c.resume(returning: v) } }
    }
    @MainActor private func hasta(_ w: WKWebView, _ s: String, _ que: String) async {
        for _ in 0..<150 { if await js(w, "!!(" + s + ")") as? Bool == true { return }; try? await Task.sleep(nanoseconds: 200_000_000) }
        let v = await js(w, "location.href+' · '+document.body.innerText.slice(0,400)")
        XCTFail(que + " — " + String(describing: v))
    }

    @MainActor func testManejarDesdeLaPagina() async throws {
        let r = RoliDeMentira(), p = Pantalla(robot: r)
        let v = UIWindow(frame: UIScreen.main.bounds); v.rootViewController = p; v.makeKeyAndVisible()
        let w = p.web!
        await hasta(w, "document.readyState==='complete' && document.querySelector('#app') && document.querySelector('#app').innerText.length>20", "abre Casa de Puntos")
        let sw = await js(w, "'serviceWorker' in navigator") as? Bool
        XCTAssertEqual(sw, true, "service worker: abrir sin señal")

        w.load(URLRequest(url: URL(string: "https://maurogasta-crypto.github.io/roli/mando.html#jugar")!))
        await hasta(w, "location.pathname==='/roli/mando.html' && document.getElementById('conectar') && window.__roli", "abre el mando")
        try await Task.sleep(nanoseconds: 1_000_000_000)
        _ = await js(w, "document.getElementById('conectar').click();0")
        await hasta(w, "/Conectado con Roli/.test(document.getElementById('estado').textContent)", "conecta por el puente")
        await hasta(w, "/Soy Roli \"el robot\"/.test(document.getElementById('consola').textContent)", "llega lo que dice Roli")
        XCTAssertTrue(r.recibido.contains("hola\n"), "\(r.recibido)")
        let foto = XCTAttachment(image: UIGraphicsImageRenderer(bounds: v.bounds).image { _ in v.drawHierarchy(in: v.bounds, afterScreenUpdates: true) })
        foto.name = "mando"; foto.lifetime = .keepAlways; add(foto)

        let frenos = r.frenos, cierres = r.cierres
        NotificationCenter.default.post(name: UIApplication.willResignActiveNotification, object: nil)
        XCTAssertEqual(r.frenos, frenos + 1, "si la app deja de verse, frena")
        _ = await js(w, "location.href='cubo.html';0")
        await hasta(w, "location.pathname==='/roli/cubo.html'", "abre el cubo")
        try await Task.sleep(nanoseconds: 600_000_000)
        XCTAssertGreaterThan(r.cierres, cierres, "al cambiar de página, suelta a Roli")
        _ = await js(w, "location.href='padres.html';0")
        try await Task.sleep(nanoseconds: 1_500_000_000)
        let sigue = await js(w, "location.pathname") as? String
        XCTAssertEqual(sigue, "/roli/cubo.html", "lo que no es de los chicos no se abre")
    }

    /// Con el Bluetooth de verdad: el simulador no tiene, y tiene que decirlo en vez de quedarse esperando.
    @MainActor func testSinBluetoothLoDice() async throws {
        let r = Roli(); var dijo: [String] = []
        r.cuenta = { dijo.append($0 + ": " + $1) }
        r.conectar()
        for _ in 0..<50 where dijo.isEmpty { try await Task.sleep(nanoseconds: 200_000_000) }
        XCTAssertFalse(dijo.isEmpty)
        print("BLUETOOTH", dijo)
        r.cerrar()
    }
}
