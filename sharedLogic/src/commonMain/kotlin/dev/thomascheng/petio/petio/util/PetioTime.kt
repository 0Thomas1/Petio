package dev.thomascheng.petio.petio.util

import kotlinx.datetime.Instant

expect fun currentEpochMillis(): Long

fun currentInstantNow(): Instant = Instant.fromEpochMilliseconds(currentEpochMillis())

fun currentIsoTimestamp(): String = currentInstantNow().toString()
