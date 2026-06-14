package com.guiibueno.priority_rate_limiter.application.dto

data class RateLimiterResult(
    val key: String,
    val flow: String,
    val rateLimit: RateLimitInfo
)

data class RateLimitInfo(
    val allowed: Boolean,
    val limit: Long,
    val remaining: Long,
    val retryAfter: Long,
)