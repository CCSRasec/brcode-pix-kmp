package dev.ccsrasec.brcode.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.inMemoryDriver
import dev.ccsrasec.brcode.data.db.BrCodeDatabase

actual fun createTestDriver(): SqlDriver = inMemoryDriver(BrCodeDatabase.Schema)
