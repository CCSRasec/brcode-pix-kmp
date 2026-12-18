import Shared
import SwiftUI

struct HistoryView: View {
    private static let dateFormat: Date.VerbatimFormatStyle = {
        let hour = Date.FormatStyle.Symbol.VerbatimHour.twoDigits(
            clock: .twentyFourHour, hourCycle: .zeroBased)
        return Date.VerbatimFormatStyle(
            format: """
                \(day: .twoDigits)/\(month: .twoDigits)/\(year: .defaultDigits) \
                \(hour: hour):\(minute: .twoDigits)
                """,
            timeZone: .current,
            calendar: Calendar(identifier: .gregorian)
        )
    }()

    @StateObject private var model = SharedViewModel(
        create: { $0.history() },
        observer: { $0.observer }
    )
    @State private var copiedId: Int64?

    private var state: HistoryUiState { model.state }
    private var viewModel: HistoryViewModel { model.viewModel }

    var body: some View {
        NavigationStack {
            content
                .navigationTitle("Histórico")
                .toolbar {
                    if !state.items.isEmpty {
                        Button("Limpar tudo", role: .destructive) { viewModel.clearAll() }
                    }
                }
                .alert(
                    state.errorMessage ?? "",
                    isPresented: Binding(
                        get: { state.errorMessage != nil },
                        set: { if !$0 { viewModel.dismissError() } }
                    )
                ) {
                    Button("OK", role: .cancel) {}
                }
        }
    }

    @ViewBuilder
    private var content: some View {
        if state.isLoading {
            ProgressView()
        } else if state.isEmpty {
            ContentUnavailableView(
                "Nenhum código", systemImage: "qrcode", description: Text("Os códigos gerados aparecem aqui."))
        } else {
            List {
                ForEach(state.items, id: \.id) { item in
                    Button {
                        UIPasteboard.general.string = item.payload
                        copiedId = item.id
                    } label: {
                        row(item)
                    }
                    .foregroundStyle(.primary)
                }
                .onDelete { offsets in
                    offsets.map { state.items[$0].id }.forEach { viewModel.delete(id: $0) }
                }
            }
        }
    }

    private func row(_ item: HistoryItemUi) -> some View {
        let date = Date(timeIntervalSince1970: TimeInterval(item.createdAtEpochMillis) / 1000)
        return VStack(alignment: .leading, spacing: 2) {
            Text(item.merchantName).font(.headline)
            Text(item.maskedKey).font(.subheadline)
            HStack {
                Text(item.amountText)
                Text("·")
                Text(date, format: Self.dateFormat)
                if copiedId == item.id {
                    Text("· copiado").foregroundStyle(.green)
                }
            }
            .font(.caption)
        }
    }
}
