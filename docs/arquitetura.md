# Arquitetura

## Módulos

```
brcode-pix-kmp/
  shared/        Kotlin Multiplatform (androidTarget, iosArm64, iosSimulatorArm64, jvm para testes)
    commonMain/
      core/          Outcome (Success/Failure), AppClock
      domain/emv/    Tlv, Crc16Ccitt, BrCodeSpec, BrCodeEncoder, BrCodeParser, ParsedBrCode, BrCodeError
      domain/pix/    PixKey, PixKeyValidator, MerchantText, Txid, StaticPix
      domain/money/  Money (centavos), MoneyError
      domain/history/ HistoryEntry, HistoryRepository
      usecase/       GeneratePixCode (formulário → payload → histórico)
      data/          SqlDelightHistoryRepository, createDatabase
      presentation/  GenerateViewModel, ReadViewModel, HistoryViewModel, StateObserver, Messages (pt-BR)
      di/            sharedModule, initKoin, expect platformModule
      sqldelight/    GeneratedCode.sq
    androidMain/   AndroidSqliteDriver, Dispatchers.IO
    iosMain/       NativeSqliteDriver, IosAppGraph, IosViewModelStore
    jvmMain/       JdbcSqliteDriver em memória (só testes)
  androidApp/    Compose + Material 3, zxing para o QR
  iosApp/        SwiftUI, Core Image para o QR, iosApp.xcodeproj
```

## Camadas

```mermaid
flowchart TD
  subgraph UI [Plataforma]
    C[Compose: GenerateScreen, ReadScreen, HistoryScreen]
    S[SwiftUI: GenerateView, ReadView, HistoryView]
    Q[QR: zxing / Core Image]
  end
  subgraph P [shared · apresentação]
    VM[GenerateViewModel · ReadViewModel · HistoryViewModel]
    SO[StateObserver - ponte para o Swift]
    M[Messages pt-BR]
  end
  subgraph D [shared · domínio]
    UC[GeneratePixCode]
    ENC[BrCodeEncoder] --- PAR[BrCodeParser]
    TLV[Tlv] --- CRC[Crc16Ccitt]
    VAL[PixKeyValidator · MerchantText · Txid · Money]
    RC[[HistoryRepository]]
  end
  subgraph DA [shared · dados]
    REPO[SqlDelightHistoryRepository]
    DB[(SQLite: Android / Native / JDBC)]
  end
  C --> VM
  S --> SO --> VM
  C --> Q
  S --> Q
  VM --> UC
  VM --> PAR
  VM --> RC
  VM --> M
  UC --> VAL
  UC --> ENC
  UC --> RC
  ENC --> TLV
  PAR --> TLV
  REPO -. implementa .-> RC
  REPO --> DB
```

As setas apontam para dentro: o domínio não conhece SQLDelight, Koin, coroutines de UI nem plataforma. `HistoryRepository` é a única porta para dados.

## Fluxo principal: gerar um código

```mermaid
sequenceDiagram
  participant U as Pessoa
  participant UI as Compose / SwiftUI
  participant VM as GenerateViewModel
  participant UC as GeneratePixCode
  participant E as BrCodeEncoder
  participant R as HistoryRepository
  U->>UI: preenche chave, nome, cidade, valor, txid
  UI->>VM: onKeyChange(...) / generate()
  VM->>VM: isGenerating = true (ignora segundo toque)
  VM->>UC: invoke(PixCodeForm)
  UC->>UC: valida os 5 campos (todos os erros de uma vez)
  alt algum campo inválido
    UC-->>VM: Failure(PixFormErrors)
    VM-->>UI: mensagem por campo
  else tudo válido
    UC->>E: encode(StaticPix)
    E-->>UC: payload com CRC16
    UC->>R: save(entry com createdAt do AppClock)
    R-->>UC: Success ou Failure(StorageError)
    UC-->>VM: Success(payload, savedToHistory)
    VM-->>UI: GeneratedCodeUi
    UI->>UI: desenha o QR e oferece "Copiar"
  end
```

## Ler um código

`ReadViewModel.read()` chama `BrCodeParser.parse` (síncrono, sem I/O). Sucesso vira um resumo legível (tipo de chave, chave, recebedor, cidade, valor, identificador, uso, CRC) e a lista crua de campos TLV; erro vira uma mensagem específica, por exemplo "CRC não confere: o código diz 5CC9, o calculado é 1A2B". A ordem das validações está no [ADR 0003](adr/0003-tlv-e-crc16.md).

## Histórico

`HistoryViewModel` coleta `repository.observeAll()` no `init`. Gerar um código em outra aba já atualiza a lista, porque o SQLDelight reemite a consulta quando a tabela muda. A lista mostra a chave mascarada (`***.456.789-**`, `f***@example.com`). Tocar num item copia o payload; apagar é por item ou tudo.

## Ciclo de vida no iOS

O Swift não coleta `Flow`. Cada tela SwiftUI tem um `SharedViewModel<VM, State>` (`@StateObject`) que cria o ViewModel por um `IosViewModelStore`, assina o `StateObserver` e, no `isolated deinit`, cancela a assinatura e limpa o store. Detalhes no [ADR 0008](adr/0008-viewmodel-e-stateflow-no-swift.md).

## Build do iOS

A fase de script "Compile Kotlin framework" do Xcode roda `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, que compila o framework estático `Shared` para a arquitetura e a configuração do build. O alvo procura o framework em `shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)` e linka com `-framework Shared -lsqlite3`. O projeto é gerado por `scripts/generate-xcodeproj.rb` (gem `xcodeproj`), para que qualquer mudança de configuração seja revisável no script.
