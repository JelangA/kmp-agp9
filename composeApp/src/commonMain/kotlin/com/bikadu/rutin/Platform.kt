package com.bikadu.rutin

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform