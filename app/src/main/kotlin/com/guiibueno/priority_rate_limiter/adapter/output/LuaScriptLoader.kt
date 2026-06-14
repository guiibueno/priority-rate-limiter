package com.guiibueno.priority_rate_limiter.adapter.output

import io.lettuce.core.cluster.api.StatefulRedisClusterConnection
import org.springframework.core.io.ResourceLoader
import org.springframework.stereotype.Component

@Component
class LuaScripts(
    private val resourceLoader: ResourceLoader,
    private val redisConnection: StatefulRedisClusterConnection<String, String>,
) {
    private val scripts: MutableMap<String, String> = mutableMapOf()
    private val folderPrefix = "lua/"

    private val priorityRateLimitScript = "priority-rate-limiter.lua"

    fun getPriorityRateLimitScript() : String {
        return getOrLoad(priorityRateLimitScript)
    }

    private fun getOrLoad(scriptName: String) : String {
        if(!scripts.containsKey(scriptName)){
            val script = load("${folderPrefix}/${scriptName}")
            val sha = redisConnection.sync().scriptLoad(script)
            scripts[scriptName] = sha
        }
        return scripts[scriptName]!!
    }

    private fun load(path: String): String {
        return resourceLoader
            .getResource("classpath:$path")
            .inputStream
            .bufferedReader()
            .use { it.readText() }
    }
}