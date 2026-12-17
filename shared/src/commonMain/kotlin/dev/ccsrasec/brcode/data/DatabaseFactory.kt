package dev.ccsrasec.brcode.data

import app.cash.sqldelight.db.SqlDriver
import dev.ccsrasec.brcode.data.db.BrCodeDatabase

const val DATABASE_NAME = "brcode.db"

fun createDatabase(driver: SqlDriver): BrCodeDatabase = BrCodeDatabase(driver)
