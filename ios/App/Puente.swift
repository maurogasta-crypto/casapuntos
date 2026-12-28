import Foundation

/// Quien habla con el robot: el de verdad (`Roli`) o uno de mentira en las pruebas. Avisa por `cuenta`: estado, conectado, dato, cortado, error.
protocol Robot: AnyObject {
    var cuenta: ((_ tipo: String, _ texto: String) -> Void)? { get set }
    func conectar()
    func enviar(_ t: String)
    func frenar()
    func cerrar()
}

/// Lo que la página puede pedirle al aparato: el MISMO `window.CasaNativa` que la APK de Android (MainActivity.java → Puente), así las páginas no distinguen.
/// Si allá se agrega una función, se agrega acá. No están las de la sesión: acá hay una sola dirección y la guarda el propio navegador.
enum Puente {
    static let inicio = "https://maurogasta-crypto.github.io/casapuntos/"
    /// casapuntos-40: practicar canciones. Es otro sitio: se abre en Safari, nunca con este puente.
    static let bandoMaps = "https://tocatoca-il7f.vercel.app/?entra=alumno"
    static let js = """
    (function () {
      var m = function (que, texto) { window.webkit.messageHandlers.casa.postMessage({ que: que, texto: String(texto == null ? '' : texto) }) };
      var si = function () { return true };
      window.CasaNativa = {
        plataforma: function () { return 'ios' },
        abreEscuela: si, camaraAdentro: si, abreGuia: si, abreCubo: si, mandoRoli: si, hablarPt: si,
        roliConectar: function () { m('roliConectar') }, roliCortar: function () { m('roliCortar') }, roliEnviar: function (t) { m('roliEnviar', t) },
        hablar: function (t) { m('hablar', t) }, abrirPermisos: function () { m('abrirPermisos') },
        abrirBandoMaps: function () { m('abrirBandoMaps') }
      };
    })();
    """

    /// Las direcciones que se abren adentro: las mismas que `esNuestra` de la APK.
    static func esNuestra(_ u: URL?) -> Bool {
        guard let u = u, u.scheme == "https", u.host == "maurogasta-crypto.github.io" else { return false }
        return u.path == "/casapuntos" || u.path.hasPrefix("/casapuntos/")
            || ["/roli/fichas.html", "/roli/guia.html", "/roli/mando.html", "/roli/cubo.html"].contains(u.path)
    }

    /// Un texto como literal de JavaScript.
    static func literal(_ s: String) -> String {
        guard let d = try? JSONSerialization.data(withJSONObject: [s]), let t = String(data: d, encoding: .utf8) else { return "''" }
        return String(t.dropFirst().dropLast()).replacingOccurrences(of: "\u{2028}", with: "\\u2028").replacingOccurrences(of: "\u{2029}", with: "\\u2029")
    }
}
