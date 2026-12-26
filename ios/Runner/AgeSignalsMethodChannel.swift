import Flutter
import UIKit
#if canImport(DeclaredAgeRange)
import DeclaredAgeRange
#endif

class AgeSignalsMethodChannel: NSObject, FlutterPlugin {
    private static let channelName = "com.feelsoftware.slidemix.age_signals"
    private static let methodCheckAgeSignals = "checkAgeSignals"

    static func register(with registry: FlutterPluginRegistry) {
        if let registrar = registry.registrar(forPlugin: channelName) {
            register(with: registrar)
        }
    }

    static func register(with registrar: FlutterPluginRegistrar) {
        let instance = AgeSignalsMethodChannel()
        let channel = FlutterMethodChannel(
            name: channelName,
            binaryMessenger: registrar.messenger()
        )
        registrar.addMethodCallDelegate(instance, channel: channel)
    }

    func handle(_ call: FlutterMethodCall, result: @escaping FlutterResult) {
        switch call.method {
        case Self.methodCheckAgeSignals:
            checkAgeSignals(result: result)
        default:
            result(FlutterMethodNotImplemented)
        }
    }

    private func checkAgeSignals(result: @escaping FlutterResult) {
        #if canImport(DeclaredAgeRange)
        if #available(iOS 26.2, *) {
            Task { @MainActor in
                await self.checkDeclaredAgeRange(result: result)
            }
            return
        }
        #endif

        // OS version does not support DeclaredAgeRange API
        result(["status": "not_required"])
    }

    #if canImport(DeclaredAgeRange)
    @available(iOS 26.2, *)
    @MainActor
    private func checkDeclaredAgeRange(result: @escaping FlutterResult) async {
        do {
            let isEligible = try await AgeRangeService.shared.isEligibleForAgeFeatures
            guard isEligible else {
                result(["status": "not_required"])
                return
            }

            guard let viewController = Self.topViewController() else {
                result(["status": "unavailable"])
                return
            }

            let response = try await AgeRangeService.shared.requestAgeRange(
                ageGates: 13, 16, 18,
                in: viewController
            )

            switch response {
            case .declinedSharing:
                result(["status": "declined"])
            case .sharing(let range):
                var payload: [String: Any] = ["status": "shared"]
                if let lowerBound = range.lowerBound {
                    payload["lowerBound"] = lowerBound
                }
                if let upperBound = range.upperBound {
                    payload["upperBound"] = upperBound
                }
                result(payload)
            @unknown default:
                result(["status": "unavailable"])
            }
        } catch {
            result(["status": "unavailable"])
        }
    }
    #endif

    @MainActor
    private static func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
        let keyWindow = scenes
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)
            ?? scenes.flatMap(\.windows).first

        var top = keyWindow?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
