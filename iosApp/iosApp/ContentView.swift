import SwiftUI

struct ContentView: View {
    var body: some View {
        TabView {
            GenerateView()
                .tabItem { Label("Gerar", systemImage: "qrcode") }
            ReadView()
                .tabItem { Label("Ler", systemImage: "doc.text.magnifyingglass") }
            HistoryView()
                .tabItem { Label("Histórico", systemImage: "clock") }
        }
    }
}
