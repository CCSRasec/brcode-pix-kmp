import Shared
import SwiftUI

struct ReadView: View {
    @StateObject private var model = SharedViewModel(
        create: { $0.read() },
        observer: { $0.observer }
    )

    private var state: ReadUiState { model.state }
    private var viewModel: ReadViewModel { model.viewModel }

    var body: some View {
        NavigationStack {
            Form {
                Section("Código copia e cola") {
                    TextField(
                        "Cole o código aqui",
                        text: Binding(get: { state.input }, set: { viewModel.onInputChange(value: $0) }),
                        axis: .vertical
                    )
                    .font(.caption.monospaced())
                    .lineLimit(4...8)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                    HStack {
                        Button("Colar") {
                            viewModel.onInputChange(value: UIPasteboard.general.string ?? "")
                        }
                        Spacer()
                        Button("Limpar", role: .destructive) { viewModel.clear() }
                        Button("Ler código") { viewModel.read() }
                            .buttonStyle(.borderedProminent)
                    }
                    .buttonStyle(.bordered)
                }
                if let error = state.errorMessage {
                    Section {
                        Label(error, systemImage: "exclamationmark.triangle")
                            .foregroundStyle(.red)
                    }
                }
                if state.hasResult {
                    Section("Resumo") {
                        ForEach(state.summary, id: \.label) { item in
                            LabeledContent(item.label, value: item.value)
                        }
                    }
                    Section("Campos TLV") {
                        ForEach(state.rawFields, id: \.id) { field in
                            VStack(alignment: .leading, spacing: 2) {
                                Text("\(field.id) · \(field.name) · \(field.length)").font(.caption.bold())
                                Text(field.value).font(.caption.monospaced())
                            }
                        }
                    }
                }
            }
            .navigationTitle("Ler Pix")
        }
    }
}
