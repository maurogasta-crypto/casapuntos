import AVFoundation
import UIKit
import WebKit

/// Casa de Puntos en el iPad: la página PUBLICADA de siempre (los cambios llegan sin reinstalar) y, sumado, lo que Safari no deja: el Bluetooth de Roli.
final class Pantalla: UIViewController, WKNavigationDelegate, WKUIDelegate, WKScriptMessageHandler {
    private(set) var web: WKWebView!
    private let robot: Robot
    private let voz = AVSpeechSynthesizer()
    private let fondo = UIColor { $0.userInterfaceStyle == .dark ? UIColor(red: 0.07, green: 0.08, blue: 0.17, alpha: 1) : UIColor(red: 0.93, green: 0.95, blue: 1, alpha: 1) }
    private var sinSenal: UIView?

    init(robot: Robot) { self.robot = robot; super.init(nibName: nil, bundle: nil) }
    required init?(coder: NSCoder) { fatalError() }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = fondo
        let c = WKWebViewConfiguration()
        c.limitsNavigationsToAppBoundDomains = true
        c.allowsInlineMediaPlayback = true
        c.mediaTypesRequiringUserActionForPlayback = []
        c.userContentController.addUserScript(WKUserScript(source: Puente.js, injectionTime: .atDocumentStart, forMainFrameOnly: true))
        c.userContentController.add(Debil(self), name: "casa")
        web = WKWebView(frame: .zero, configuration: c)
        web.navigationDelegate = self
        web.uiDelegate = self
        web.allowsBackForwardNavigationGestures = true
        web.allowsLinkPreview = false   // un dedo apoyado es sólo un toque
        web.isOpaque = false
        web.backgroundColor = .clear
        web.scrollView.backgroundColor = .clear
        web.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(web)
        NSLayoutConstraint.activate([
            web.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor), web.bottomAnchor.constraint(equalTo: view.bottomAnchor),
            web.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor), web.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor)
        ])
        robot.cuenta = { [weak self] tipo, texto in
            self?.web.evaluateJavaScript("window.__roli&&window.__roli(\(Puente.literal(tipo)),\(Puente.literal(texto)));0", completionHandler: nil)
        }
        // Si la app deja de verse, Roli no sigue andando solo.
        NotificationCenter.default.addObserver(self, selector: #selector(seVa), name: UIApplication.willResignActiveNotification, object: nil)
        abrir()
    }

    // El borde de abajo está al lado de las flechas del mando: el primer deslizamiento es de la página, no del iPad.
    override var preferredScreenEdgesDeferringSystemGestures: UIRectEdge { .bottom }

    @objc private func seVa() { robot.frenar() }
    @objc func abrir() {
        sinSenal?.removeFromSuperview(); sinSenal = nil
        web.load(URLRequest(url: URL(string: Puente.inicio)!))
    }

    // ── Lo que pide la página ──
    func userContentController(_ c: WKUserContentController, didReceive m: WKScriptMessage) {
        guard m.frameInfo.isMainFrame, Puente.esNuestra(m.frameInfo.request.url), let d = m.body as? [String: Any], let que = d["que"] as? String else { return }
        let texto = d["texto"] as? String ?? ""
        switch que {
        case "roliConectar": robot.conectar()
        case "roliEnviar": robot.enviar(texto)
        case "roliCortar": robot.cerrar(); robot.cuenta?("cortado", "Desconectado.")
        case "hablar": hablar(texto)
        case "abrirPermisos": if let u = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(u) }
        case "abrirBandoMaps": if let u = URL(string: Puente.bandoMaps) { UIApplication.shared.open(u) }
        default: break
        }
    }

    private func hablar(_ t: String) {
        guard !t.isEmpty, t.count <= 600 else { return }
        guard let v = AVSpeechSynthesisVoice(language: "pt-BR") else { return avisar("No hay voz en portugués en este iPad. Se instala en Ajustes → Accesibilidad → Contenido leído.") }
        try? AVAudioSession.sharedInstance().setCategory(.playback, options: .mixWithOthers)
        voz.stopSpeaking(at: .immediate)
        let u = AVSpeechUtterance(string: t)
        u.voice = v
        u.rate = AVSpeechUtteranceDefaultSpeechRate * 0.85
        voz.speak(u)
    }

    // ── Adónde se puede ir ──
    func webView(_ w: WKWebView, decidePolicyFor a: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        if let marco = a.targetFrame, !marco.isMainFrame { return decisionHandler(.allow) }
        if Puente.esNuestra(a.request.url) { return decisionHandler(.allow) }
        if a.navigationType == .linkActivated { avisar("Ese enlace no se abre en esta app") }
        decisionHandler(.cancel)
    }
    func webView(_ w: WKWebView, createWebViewWith c: WKWebViewConfiguration, for a: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
        if Puente.esNuestra(a.request.url) { w.load(a.request) }   // un enlace a otra ventana se abre en ésta
        return nil
    }
    // Al cambiar de página, la nueva no sabe que Roli estaba conectado: se lo frena y se lo suelta.
    func webView(_ w: WKWebView, didCommit n: WKNavigation!) {
        robot.frenar()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) { [robot] in robot.cerrar() }
    }
    func webView(_ w: WKWebView, didFailProvisionalNavigation n: WKNavigation!, withError e: Error) {
        let x = e as NSError
        if x.domain == NSURLErrorDomain && x.code != NSURLErrorCancelled { mostrarSinSenal() }
    }
    func webViewWebContentProcessDidTerminate(_ w: WKWebView) { robot.frenar(); w.reload() }

    private func mostrarSinSenal() {
        guard sinSenal == nil else { return }
        let t = UILabel()
        t.text = "No hay internet.\nCuando vuelva, tocá el botón."
        t.numberOfLines = 0; t.textAlignment = .center; t.font = .systemFont(ofSize: 22, weight: .semibold)
        let b = UIButton(type: .system)
        b.setTitle("Probar de nuevo", for: .normal); b.titleLabel?.font = .systemFont(ofSize: 22, weight: .bold)
        b.addTarget(self, action: #selector(abrir), for: .touchUpInside)
        let p = UIStackView(arrangedSubviews: [t, b])
        p.axis = .vertical; p.spacing = 24; p.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(p)
        NSLayoutConstraint.activate([p.centerXAnchor.constraint(equalTo: view.centerXAnchor), p.centerYAnchor.constraint(equalTo: view.centerYAnchor)])
        sinSenal = p
    }

    // ── La cámara de la ficha: sólo video y sólo nuestra dirección (el permiso del iPad lo pide él la primera vez) ──
    func webView(_ w: WKWebView, requestMediaCapturePermissionFor o: WKSecurityOrigin, initiatedByFrame f: WKFrameInfo, type: WKMediaCaptureType, decisionHandler: @escaping (WKPermissionDecision) -> Void) {
        decisionHandler(type == .camera && o.protocol == "https" && o.host == "maurogasta-crypto.github.io" ? .grant : .deny)
    }

    // ── Los carteles de la página (WKWebView no los muestra solo) ──
    private func avisar(_ t: String, _ fin: @escaping () -> Void = {}) {
        let a = UIAlertController(title: nil, message: t, preferredStyle: .alert)
        a.addAction(UIAlertAction(title: "Listo", style: .default) { _ in fin() })
        if presentedViewController == nil { present(a, animated: true) } else { fin() }
    }
    func webView(_ w: WKWebView, runJavaScriptAlertPanelWithMessage t: String, initiatedByFrame f: WKFrameInfo, completionHandler fin: @escaping () -> Void) { avisar(t, fin) }
    func webView(_ w: WKWebView, runJavaScriptConfirmPanelWithMessage t: String, initiatedByFrame f: WKFrameInfo, completionHandler fin: @escaping (Bool) -> Void) {
        guard presentedViewController == nil else { return fin(false) }
        let a = UIAlertController(title: nil, message: t, preferredStyle: .alert)
        a.addAction(UIAlertAction(title: "No", style: .cancel) { _ in fin(false) })
        a.addAction(UIAlertAction(title: "Sí", style: .default) { _ in fin(true) })
        present(a, animated: true)
    }
}

/// WebKit retiene a quien escucha los mensajes; así no se retienen entre los dos.
private final class Debil: NSObject, WKScriptMessageHandler {
    weak var d: WKScriptMessageHandler?
    init(_ d: WKScriptMessageHandler) { self.d = d }
    func userContentController(_ c: WKUserContentController, didReceive m: WKScriptMessage) { d?.userContentController(c, didReceive: m) }
}
