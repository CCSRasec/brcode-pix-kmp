# 0006 — Histórico local com SQLDelight

**Status:** aceita

## Contexto

O histórico guarda os códigos gerados para copiar de novo depois. Precisa funcionar em Android e iOS com o mesmo comportamento, ser observável (a lista atualiza sozinha quando um código é gerado em outra aba) e ter regras: sem duplicados e com limite de tamanho.

## Decisão

**SQLDelight 2** com o schema em `shared/src/commonMain/sqldelight/.../GeneratedCode.sq`:

- `payload` é `UNIQUE`; `INSERT OR REPLACE` faz o mesmo código gerado de novo subir para o topo com a data nova, sem duplicar;
- depois de cada gravação, na mesma transação, `trimTo` apaga o que passar dos 50 mais recentes (`HistoryRepository.LIMIT`);
- `created_at` em epoch millis UTC, vindo do `AppClock` injetado; a formatação no fuso e no locale do aparelho é da UI;
- `selectAll().asFlow().mapToList(io)` entrega um `Flow` que reemite a cada mudança na tabela.

Driver por plataforma, entregue pelo Koin (`platformModule`): `AndroidSqliteDriver`, `NativeSqliteDriver` (iOS, linkado com `-lsqlite3`) e `JdbcSqliteDriver` em memória no alvo JVM, usado só em testes.

O repositório é a fronteira de erro: exceção do driver vira `Outcome.Failure(StorageError)`, e `CancellationException` é relançada. Uma linha com tipo de chave desconhecido é ignorada na leitura, em vez de derrubar a lista.

## Alternativas consideradas

- **multiplatform-settings (chave-valor)**: mais simples, mas guardar uma lista serializada em uma chave exige reescrever tudo a cada item, não é observável por padrão e as regras de duplicado e limite viram código manual.
- **Room KMP**: hoje também é multiplataforma, mas pede KSP e tem mais configuração no iOS. SQLDelight gera código a partir de SQL puro, que é fácil de revisar.
- **Cifrar o banco (SQLCipher)**: o histórico guarda códigos de cobrança que a própria pessoa gerou para divulgar; não há segredo nem dado de terceiros. O custo (biblioteca nativa de alguns MB, gestão de chave) não se paga. Em vez disso, o banco fica fora do backup do Android e a lista mostra a chave mascarada.

## Consequências

- Testes do repositório rodam com SQLite de verdade (em memória), na JVM e no Android unit test, sem emulador.
- Migração de schema ainda não existe (versão 1); a primeira mudança de tabela vai precisar de um arquivo `1.sqm`.
- Se gravar falhar, o código gerado continua válido e a tela avisa que não entrou no histórico ([ADR 0002](0002-o-que-fica-no-shared.md)).
