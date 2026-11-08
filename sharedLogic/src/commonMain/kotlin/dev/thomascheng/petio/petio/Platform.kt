package dev.thomascheng.petio.petio

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform