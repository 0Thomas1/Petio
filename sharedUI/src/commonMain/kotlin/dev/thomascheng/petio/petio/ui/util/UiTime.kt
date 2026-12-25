package dev.thomascheng.petio.petio.ui.util

import dev.thomascheng.petio.petio.util.currentEpochMillis
import kotlinx.datetime.Instant

internal fun currentInstant(): Instant = Instant.fromEpochMilliseconds(currentEpochMillis())
