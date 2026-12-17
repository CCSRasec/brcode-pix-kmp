package dev.ccsrasec.brcode.di

import dev.ccsrasec.brcode.core.AppClock
import dev.ccsrasec.brcode.data.SqlDelightHistoryRepository
import dev.ccsrasec.brcode.data.createDatabase
import dev.ccsrasec.brcode.domain.history.HistoryRepository
import dev.ccsrasec.brcode.presentation.GenerateViewModel
import dev.ccsrasec.brcode.presentation.HistoryViewModel
import dev.ccsrasec.brcode.presentation.ReadViewModel
import dev.ccsrasec.brcode.usecase.GeneratePixCode
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

internal val IoDispatcher = named("io")

/** Cada plataforma entrega o [app.cash.sqldelight.db.SqlDriver] e o dispatcher de IO. */
internal expect val platformModule: Module

val sharedModule: Module =
    module {
        single<AppClock> { AppClock.System }
        single { createDatabase(get()) }
        single<HistoryRepository> { SqlDelightHistoryRepository(get(), get<CoroutineDispatcher>(IoDispatcher)) }
        factory { GeneratePixCode(get(), get()) }
        viewModelOf(::GenerateViewModel)
        viewModelOf(::ReadViewModel)
        viewModelOf(::HistoryViewModel)
    }

fun initKoin(appDeclaration: KoinAppDeclaration = {}): KoinApplication =
    startKoin {
        appDeclaration()
        modules(platformModule, sharedModule)
    }
