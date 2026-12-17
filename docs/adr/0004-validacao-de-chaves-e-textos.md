# 0004 — Validação de chaves Pix e normalização de nome, cidade e identificador

**Status:** aceita

## Contexto

Um código com chave inválida é gerado sem erro e só falha na hora de pagar, no app do banco de outra pessoa. Validar na geração é o que dá confiança para quem cobra. Nome e cidade têm limite de tamanho e, na prática, alguns leitores tratam o payload como ASCII.

## Decisão

### Chave: tipo escolhido pela pessoa, validação por tipo

Um número de 11 dígitos pode ser CPF ou celular sem DDI; adivinhar o tipo daria resultado errado sem aviso. Na geração, o tipo vem do formulário. Na leitura, o tipo é inferido (`detectType`) só para exibir, e uma chave não reconhecida aparece como "Não reconhecido", sem bloquear.

| Tipo | Aceita na entrada | Vai para o payload | Regra |
|---|---|---|---|
| CPF | `123.456.789-09` ou só dígitos | 11 dígitos | dígitos verificadores; todos os dígitos iguais é inválido |
| CNPJ | com ou sem máscara, numérico ou alfanumérico | 14 caracteres maiúsculos | 12 primeiros A–Z/0–9, 2 DVs numéricos; valor de cada caractere = código ASCII − 48 (regra do CNPJ alfanumérico) |
| E-mail | qualquer caixa | minúsculas | formato de e-mail, até 77 caracteres |
| Celular | `(11) 98765-4321`, `+55 11 ...`, 10 ou 11 dígitos | `+55` + DDD + número | DDD com dois dígitos de 1 a 9; móvel com 9 dígitos começando por 9; fixo com 8 começando por 2–5 |
| Aleatória | UUID em qualquer caixa | minúsculas | formato `8-4-4-4-12` hexadecimal |

O limite de 77 caracteres vem do template 26: 99 − 18 (GUI) − 4 (cabeçalho do subcampo 01).

### Nome e cidade

`MerchantText` passa para maiúsculas, troca letra acentuada e cedilha pela letra base, transforma qualquer outro símbolo em espaço, junta espaços repetidos e corta em 25 (nome) ou 15 (cidade), sem deixar espaço no fim. Se não sobrar nada, é erro. A tela mostra o resultado normalizado depois de gerar, para ninguém ser surpreendido.

### Identificador (txid)

Opcional, até 25 caracteres `[A-Za-z0-9]`. Vazio vira `***`. Caractere inválido é **erro, não remoção**: quem usa o identificador para conciliar precisa que o valor seja exatamente o que digitou.

### Todos os erros de uma vez

`GeneratePixCode` valida os cinco campos e devolve `PixFormErrors` com todos os problemas, não só o primeiro.

## Alternativas consideradas

- **Detectar o tipo da chave automaticamente na geração**: ambíguo entre CPF e celular; descartado.
- **Remover símbolos do txid em silêncio**: muda o valor que a pessoa usa para conciliar; descartado.
- **Manter pontuação no nome (`.`, `-`)**: o padrão permite mais caracteres, mas A–Z, 0–9 e espaço é o subconjunto que nenhum leitor rejeita.

## Consequências

- Documentos usados em testes e exemplos são fictícios, válidos só no dígito verificador. O exemplo de CNPJ alfanumérico é o da documentação pública da Receita (`12.ABC.345/01DE-35`).
- O app não consulta o DICT: uma chave bem formada pode não estar registrada. Isso é dito na seção de limitações do README.
