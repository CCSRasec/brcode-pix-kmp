import Shared
import SwiftUI

struct GenerateView: View {
    @StateObject private var model = SharedViewModel(
        create: { $0.generate() },
        observer: { $0.observer }
    )

    var body: some View {
        NavigationStack {
            Group {
                if let result = model.state.result {
                    GeneratedCodeCard(result: result) { model.viewModel.clearResult() }
                } else {
                    form
                }
            }
            .navigationTitle("Gerar Pix")
        }
    }

    private var state: GenerateUiState { model.state }
    private var viewModel: GenerateViewModel { model.viewModel }

    private var form: some View {
        Form {
            Section("Tipo de chave") {
                Picker(
                    "Tipo",
                    selection: Binding(
                        get: { state.keyType },
                        set: { viewModel.onKeyTypeChange(type: $0) }
                    )
                ) {
                    ForEach(state.keyTypeOptions, id: \.type) { option in
                        Text(option.label).tag(option.type)
                    }
                }
                .pickerStyle(.menu)
            }
            Section {
                field("Chave Pix", text: state.key, prompt: state.keyPlaceholder, error: state.keyError) {
                    viewModel.onKeyChange(value: $0)
                }
                .textInputAutocapitalization(.never)
                .keyboardType(keyboard(for: state.keyType))
                field("Nome do recebedor", text: state.merchantName, error: state.merchantNameError) {
                    viewModel.onMerchantNameChange(value: $0)
                }
                field("Cidade", text: state.merchantCity, error: state.merchantCityError) {
                    viewModel.onMerchantCityChange(value: $0)
                }
            } footer: {
                Text("Nome e cidade saem sem acento e em maiúsculas (até 25 e 15 caracteres).")
            }
            Section {
                field("Valor (opcional)", text: state.amount, prompt: "0,00", error: state.amountError) {
                    viewModel.onAmountChange(value: $0)
                }
                .keyboardType(.decimalPad)
                field("Identificador (opcional)", text: state.txid, error: state.txidError) {
                    viewModel.onTxidChange(value: $0)
                }
                .textInputAutocapitalization(.characters)
            } footer: {
                Text("Sem valor, quem paga digita o valor no app do banco.")
            }
            Section {
                Button {
                    viewModel.generate()
                } label: {
                    if state.isGenerating {
                        ProgressView()
                    } else {
                        Text("Gerar código").frame(maxWidth: .infinity)
                    }
                }
                .disabled(state.isGenerating)
            }
        }
    }

    private func field(
        _ title: String,
        text: String,
        prompt: String? = nil,
        error: String?,
        onChange: @escaping @MainActor (String) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            TextField(title, text: Binding(get: { text }, set: onChange), prompt: prompt.map { Text($0) })
                .autocorrectionDisabled()
            if let error {
                Text(error)
                    .font(.caption)
                    .foregroundStyle(.red)
            }
        }
    }

    private func keyboard(for type: PixKeyType) -> UIKeyboardType {
        switch type {
        case .email: .emailAddress
        case .phone: .phonePad
        default: .asciiCapable
        }
    }
}

private struct GeneratedCodeCard: View {
    let result: GeneratedCodeUi
    let onNew: () -> Void
    @State private var copied = false

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                QRCodeView(payload: result.payload)
                Text(result.merchantName).font(.headline)
                Text("\(result.merchantCity) · \(result.maskedKey)").font(.subheadline)
                Text(result.amountText).font(.title2.bold())
                Text("Identificador: \(result.txidText)").font(.caption)
                Text(result.payload)
                    .font(.caption.monospaced())
                    .textSelection(.enabled)
                    .padding(8)
                    .background(.quaternary, in: RoundedRectangle(cornerRadius: 8))
                if !result.savedToHistory {
                    Text("Não foi possível salvar no histórico, mas o código é válido.")
                        .font(.caption)
                        .foregroundStyle(.red)
                }
                Button(copied ? "Copiado" : "Copiar código") {
                    UIPasteboard.general.string = result.payload
                    copied = true
                }
                .buttonStyle(.borderedProminent)
                Button("Gerar outro", action: onNew)
                    .buttonStyle(.bordered)
            }
            .padding()
        }
    }
}
