# 0009 — QR Code renderizado com a biblioteca de cada plataforma

**Status:** aceita

## Contexto

O payload precisa virar QR Code na tela. Gerar a matriz QR (Reed-Solomon, máscaras, versões) em `commonMain` é algumas centenas de linhas de código difícil de revisar, sem relação com a regra de negócio do Pix.

## Decisão

- O `shared` entrega **só o texto do payload**.
- **Android**: `com.google.zxing:core` (só o núcleo, sem a parte de câmera). A matriz é gerada em 1 pixel por módulo e ampliada pelo Compose com `FilterQuality.None`, para não borrar. Correção de erro nível M, margem de 2 módulos.
- **iOS**: `CIFilter.qrCodeGenerator()` do Core Image, nativo, sem dependência. Correção M e `.interpolation(.none)` na ampliação.
- Fundo branco forçado nas duas plataformas, também no tema escuro, porque alguns leitores não lêem QR invertido.

## Alternativas consideradas

- **Gerador de QR em `commonMain`**: um só código, mas grande e fora do foco; uma biblioteca KMP de QR seria mais uma dependência para trocar uma função de 10 linhas em cada lado.
- **Compose Multiplatform + biblioteca de QR multiplataforma**: só faria sentido com UI compartilhada ([ADR 0001](0001-kmp-com-ui-nativa.md)).

## Consequências

- Há um teste no `androidApp` que gera a matriz com zxing e a decodifica de volta com o leitor do próprio zxing, conferindo que o QR contém exatamente o payload.
- O lado iOS não tem teste automatizado (exigiria target de testes no Xcode e simulador); é uma chamada direta ao Core Image.
