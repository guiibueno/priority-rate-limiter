package com.guiibueno.priority_rate_limiter.application.ports.input

import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterRequest
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterResult

interface RateLimitPort {
    suspend fun handle(request: RateLimiterRequest) : RateLimiterResult
}