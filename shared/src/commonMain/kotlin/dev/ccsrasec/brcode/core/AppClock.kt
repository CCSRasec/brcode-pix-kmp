package dev.ccsrasec.brcode.core

import kotlin.time.Clock

fun interface AppClock {
    fun nowEpochMillis(): Long

    companion object {
        val System: AppClock = AppClock { Clock.System.now().toEpochMilliseconds() }
    }
}
