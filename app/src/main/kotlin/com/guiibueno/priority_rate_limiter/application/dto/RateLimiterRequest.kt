package com.guiibueno.priority_rate_limiter.application.dto

data class RateLimiterRequest(
    val key: String,
    val flow: String,
)