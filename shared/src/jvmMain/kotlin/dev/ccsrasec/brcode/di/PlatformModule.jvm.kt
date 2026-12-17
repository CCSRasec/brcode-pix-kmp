package dev.ccsrasec.brcode.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.ccsrasec.brcode.data.db.BrCodeDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

// O alvo JVM existe para rodar a suíte rápido; banco em memória basta.
internal actual val platformModule: Module =
    module {
        single<SqlDriver> {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { BrCodeDatabase.Schema.create(it) }
        }
        single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
    }
