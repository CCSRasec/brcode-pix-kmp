package dev.ccsrasec.brcode.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.ccsrasec.brcode.data.db.BrCodeDatabase

actual fun createTestDriver(): SqlDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { BrCodeDatabase.Schema.create(it) }
