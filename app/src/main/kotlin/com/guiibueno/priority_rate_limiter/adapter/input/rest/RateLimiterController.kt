package com.guiibueno.priority_rate_limiter.adapter.input.rest

import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterRequest
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterResult
import com.guiibueno.priority_rate_limiter.application.ports.input.RateLimitPort
import kotlinx.coroutines.runBlocking
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/rate-limiter")
class RateLimiterController(
    //@Qualifier("defaultRateLimit")
    @Qualifier("priorityRateLimit")
    private val rateLimitPort: RateLimitPort,
) {

    @PostMapping()
    fun handle(
        @RequestBody request: RateLimiterRequest,
    ): ResponseEntity<RateLimiterResult> = runBlocking {
        val result = rateLimitPort.handle(request)

        ResponseEntity.ok(result)
    }
}