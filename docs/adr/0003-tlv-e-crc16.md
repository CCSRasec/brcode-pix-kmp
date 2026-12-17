# 0003 — Encoder e parser TLV e CRC16 escritos no domínio

**Status:** aceita

## Contexto

O BR Code segue o EMV QRCPS-MPM: uma sequência de campos `ID (2 dígitos) + tamanho (2 dígitos) + valor`, com templates aninhados (26 = conta Pix, 62 = dados adicionais) e o campo 63 no fim com um CRC16 calculado sobre todo o payload, incluindo o próprio cabeçalho `6304`.

## Decisão

- **`Tlv`**: `encode(id, value)` exige ID numérico de 2 dígitos e valor de até 99 caracteres (`require`, porque o domínio nunca deveria chamar com valor maior); `decode(text)` devolve `Outcome` com a posição exata do problema (`InvalidId`, `InvalidLength`, `Truncated`).
- **`Crc16Ccitt`**: CRC-16/CCITT-FALSE, polinômio `0x1021`, valor inicial `0xFFFF`, sem reflexão e sem XOR final; saída em 4 dígitos hexadecimais maiúsculos. Vetor de checagem `"123456789"` → `0x29B1`.
- **`BrCodeEncoder`**: monta os campos na ordem do manual do BCB (00, 26, 52, 53, 54 opcional, 58, 59, 60, 62, 63). Sem valor, o campo 54 é omitido; sem identificador, o 62.05 vale `***`. O campo 01 (ponto de iniciação) é omitido, o que significa código reutilizável.
- **`BrCodeParser`**, nesta ordem:
  1. estrutura TLV (erro de estrutura com posição);
  2. CRC: o campo 63 tem que ser o último e ter 4 caracteres; o valor é comparado sem diferenciar maiúsculas;
  3. campos duplicados;
  4. campo 00 primeiro e campos obrigatórios (00, 52, 53, 58, 59, 60, 62);
  5. valores fixos (00 = `01`, 53 = `986`, 58 = `BR`, 52 com 4 dígitos);
  6. conta Pix procurada em qualquer ID de 26 a 51 com GUI `br.gov.bcb.pix` (sem diferenciar maiúsculas); sem chave e com URL (25) é código dinâmico, informado como não suportado;
  7. tamanhos (nome ≤ 25, cidade ≤ 15, chave ≤ 77, txid ≤ 25) e formato do valor.

O CRC vem antes dos campos de propósito: um código corrompido no meio deve dizer "CRC não confere", não "campo 53 com valor inesperado", que mandaria a pessoa procurar o problema no lugar errado.

```mermaid
flowchart TD
  A[texto colado] --> B{TLV válido?}
  B -- não --> E1[Malformed posição]
  B -- sim --> C{63 no fim e CRC confere?}
  C -- não --> E2[MissingCrc / CrcMismatch]
  C -- sim --> D{duplicados, obrigatórios, fixos}
  D -- erro --> E3[DuplicateField / MissingField / InvalidField]
  D -- ok --> F{conta Pix 26..51}
  F -- não --> E4[NotPix / DynamicCodeNotSupported]
  F -- sim --> G[ParsedBrCode]
```

## Alternativas consideradas

- **Biblioteca de BR Code de terceiros**: há várias, a maioria só para JVM ou JS e sem suporte a Kotlin/Native. E o ponto do projeto é mostrar o padrão por dentro.
- **CRC por tabela pré-calculada (256 entradas)**: mais rápido, mas o payload tem no máximo algumas centenas de bytes; a versão bit a bit é mais fácil de revisar contra o padrão.
- **Parser tolerante (ignorar CRC errado e mostrar os campos)**: útil para depuração, perigoso para quem vai pagar. O app mostra o erro e os valores esperado e encontrado.

## Consequências

- Os testes comparam o encoder com payloads calculados fora do app (Python, `binascii.crc_hqx`), para não validar o CRC com ele mesmo.
- Tamanho é contado em caracteres. Para o payload gerado, que é ASCII, coincide com bytes. Um código de terceiros com acento no nome pode ter tamanho em bytes diferente; o parser segue os caracteres e documenta isso como limitação.
- Código dinâmico (com URL `pix.example/...`) exigiria buscar o payload JWS no PSP; fora do escopo.
