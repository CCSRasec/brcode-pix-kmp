package dev.ccsrasec.brcode.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.ccsrasec.brcode.data.DATABASE_NAME
import dev.ccsrasec.brcode.data.db.BrCodeDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformModule: Module =
    module {
        single<SqlDriver> { AndroidSqliteDriver(BrCodeDatabase.Schema, androidContext(), DATABASE_NAME) }
        single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
    }
