package com.guiibueno.priority_rate_limiter.application.services.priority

import com.guiibueno.priority_rate_limiter.application.dto.RateLimitInfo
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterRequest
import com.guiibueno.priority_rate_limiter.application.dto.RateLimiterResult
import com.guiibueno.priority_rate_limiter.application.ports.input.RateLimitPort
import com.guiibueno.priority_rate_limiter.application.ports.output.FlowSettingsOutputPort
import com.guiibueno.priority_rate_limiter.adapter.output.LuaScripts
import com.guiibueno.priority_rate_limiter.application.ports.output.KeySettingsOutputPort
import io.lettuce.core.ScriptOutputType
import io.lettuce.core.api.StatefulRedisConnection
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper

@Service("priorityRateLimit")
class PriorityRateLimitService(
    private val luaScripts: LuaScripts,
    private val redisConnection: StatefulRedisClusterConnection<String, String>,
    private val flowSettings: FlowSettingsOutputPort,
    private val keySettingsOutputPort: KeySettingsOutputPort,
) : RateLimitPort {
    private val objectMapper = ObjectMapper()

    private fun execute(request: RateLimiterRequest) : RateLimitInfo {
        val keyCapacity = keySettingsOutputPort.getCapacity(request.key)
        val sha = luaScripts.getPriorityRateLimitScript()
        val flows = flowSettings.get()

        val flowsPayload = flows.map {
            mapOf(
                "name" to it.key,
                "weight" to it.weight,
                "priority" to it.priority,
                "capacity" to it.evaluateCapacity(keyCapacity),
                "rate" to it.evaluateCapacity(keyCapacity),
            )
        }
        val flowsJson = objectMapper.writeValueAsString(flowsPayload)

        val keyPrefix = "rl:{${request.key}}"
        val keys = (listOf("$keyPrefix:global") + flows.map { "$keyPrefix:flow:${it.key}" }).toTypedArray()

        val values = arrayOf(
            System.currentTimeMillis().toString(),
            keyCapacity.toString(),
            keyCapacity.toString(),
            flowsJson,
            request.flow,
        )

        val resultJson: String = redisConnection.sync().evalsha(
            sha,
            ScriptOutputType.VALUE,
            keys,
            *values
        )

        val node = objectMapper.readTree(resultJson)

        return RateLimitInfo(
            allowed = node["allowed"].asBoolean(),
            limit = node["limit"].asLong(),
            remaining = node["remaining"].asLong(),
            retryAfter = node["retryAfter"].asLong(),
        )
    }

    override suspend fun handle(request: RateLimiterRequest): RateLimiterResult {
        val rateLimit = execute(request)

        val result =  RateLimiterResult(
            key = request.key,
            flow = request.flow,
            rateLimit = rateLimit
        )

        return result
    }
}
