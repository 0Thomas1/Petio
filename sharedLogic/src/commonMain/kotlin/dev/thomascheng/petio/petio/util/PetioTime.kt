package dev.thomascheng.petio.petio.util

import kotlinx.datetime.Clock

fun currentEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
