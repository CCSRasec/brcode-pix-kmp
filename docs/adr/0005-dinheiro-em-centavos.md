# 0005 — Dinheiro em centavos e formato do campo 54

**Status:** aceita

## Contexto

O campo 54 do BR Code leva o valor como texto com ponto decimal (`"123.45"`), até 13 caracteres. A pessoa digita em pt-BR (`"1.234,56"`). Converter via `Double` erra centavos (`0.1 + 0.2`), e arredondar sem avisar muda o valor cobrado.

## Decisão

- `Money(cents: Long)`, nunca negativo. Todo cálculo e comparação em inteiros.
- **Payload**: `toPayloadAmount()` = `reais + "." + centavos com 2 dígitos`. Máximo `9999999999.99` (`Money.MAX`), o que cabe nos 13 caracteres.
- **Leitura do payload**: `fromPayloadAmount` aceita 0, 1 ou 2 casas (`10`, `10.5`, `10.50`), rejeita vírgula, sinal, notação científica e mais de 2 casas. Valor zero é campo inválido.
- **Entrada do usuário** (`parseUserInput`):
  - vírgula é sempre separador decimal;
  - sem vírgula, um único ponto seguido de 1 ou 2 dígitos no fim é decimal (`12.50`); qualquer outro ponto é milhar e precisa de grupos de 3 (`1.234`);
  - **mais de duas casas é erro (`TooManyDecimals`), não arredondamento**: em cobrança, o valor tem que ser exatamente o digitado;
  - zero, vazio e acima do máximo têm erros próprios.
- **Exibição**: `formatBrl()` (`R$ 1.234,56`) só com inteiros, no shared, para Android e iOS mostrarem igual.

## Alternativas consideradas

- **`Double` ou `BigDecimal`**: `Double` erra; `BigDecimal` não existe em `commonMain` sem biblioteca extra, e 2 casas fixas cabem num `Long`.
- **Arredondar meio-para-par ao digitar 3 casas**: é o que eu faria ao converter valor vindo de API, mas aqui a fonte é uma pessoa; pedir a correção é mais honesto do que cobrar um valor diferente.
- **Máscara de centavos no campo (digitar 1050 vira 10,50)**: boa UX, mas exige um `VisualTransformation` no Compose e um formatter próprio no SwiftUI. Deixei o parser tolerante a formatos comuns.

## Consequências

- `Long` comporta bem mais que o máximo do padrão; o limite real é o do campo 54.
- A regra de "ponto com 1 ou 2 dígitos é decimal" interpreta `1.234` como mil duzentos e trinta e quatro reais, como um brasileiro leria. Coberto por teste.
