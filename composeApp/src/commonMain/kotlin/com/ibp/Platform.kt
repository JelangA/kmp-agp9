package com.ibp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform