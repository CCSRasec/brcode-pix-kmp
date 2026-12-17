import CoreImage
import CoreImage.CIFilterBuiltins
import SwiftUI

/// QR Code gerado pelo Core Image, sem dependência externa. O módulo `shared` só entrega o payload.
struct QRCodeView: View {
    let payload: String

    var body: some View {
        if let image = Self.render(payload) {
            Image(decorative: image, scale: 1)
                .interpolation(.none)
                .resizable()
                .scaledToFit()
                .frame(width: 240, height: 240)
                .background(Color.white)
                .accessibilityLabel("QR Code do Pix")
        } else {
            Text("Não foi possível desenhar o QR Code.")
                .foregroundStyle(.red)
        }
    }

    private static let context = CIContext()

    static func render(_ payload: String) -> CGImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(payload.utf8)
        filter.correctionLevel = "M"
        guard let output = filter.outputImage else { return nil }
        return context.createCGImage(output, from: output.extent)
    }
}
