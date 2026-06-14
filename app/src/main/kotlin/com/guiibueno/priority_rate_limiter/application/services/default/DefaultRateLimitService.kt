package com.guiibueno.priority_rate_limiter.application.services.default

import com.guiibueno.priority_rate_limiter.application.dto.RateLimitInfo
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterRequest
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterResult
import com.guiibueno.priority_rate_limiter.application.ports.input.RateLimitPort
import com.guiibueno.priority_rate_limiter.application.ports.output.KeySettingsOutputPort
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.BucketConfiguration
import io.github.bucket4j.distributed.BucketProxy
import io.github.bucket4j.distributed.proxy.ProxyManager
import org.springframework.stereotype.Service
import java.time.Duration

@Service("defaultRateLimit")
class DefaultRateLimitService(
    private val proxyManager: ProxyManager<String>,
    private val keySettingsOutputPort: KeySettingsOutputPort,
) : RateLimitPort {
    override suspend fun handle(request: RateLimiterRequest): RateLimiterResult {
        val keyCapacity = keySettingsOutputPort.getCapacity(request.key)
        val bucket = resolveBucket(request, keyCapacity)
        val bucketResult = bucket.tryConsumeAndReturnRemaining(1)

        val result = RateLimitInfo(
            allowed = bucketResult.isConsumed,
            limit = keyCapacity,
            remaining = bucketResult.remainingTokens,
            retryAfter = bucketResult.nanosToWaitForReset
        )

        return RateLimiterResult(
            key = request.key,
            flow = request.flow,
            rateLimit = result
        )
    }

    private fun resolveBucket(
        request: RateLimiterRequest,
        capacity: Long
    ) : BucketProxy {
        return proxyManager
            .builder()
            .build("rl-key:${request.key}") {

                BucketConfiguration.builder()
                    .addLimit(
                        Bandwidth.builder()
                            .capacity(capacity)
                            .refillGreedy(capacity, Duration.ofSeconds(1))
                            .build()
                    )
                    .build()
            }
    }
}