package com.guiibueno.priority_rate_limiter.adapter.output

import com.guiibueno.priority_rate_limiter.application.models.FlowSettings
import com.guiibueno.priority_rate_limiter.application.ports.output.FlowSettingsOutputPort
import org.springframework.stereotype.Component

@Component
class FlowSettingsRepository : FlowSettingsOutputPort {
    private val flows: MutableMap<String, FlowSettings> = mutableMapOf()

    init {
        flows["p1"] = FlowSettings("p1", 70, 1)
        flows["p2"] = FlowSettings("p2", 30, 2)
        flows["p3"] = FlowSettings("p3", 0, 90)
    }

    override fun get(): List<FlowSettings> {
        return flows.values.toList()
    }

    override fun getByKey(key: String): FlowSettings {
        if(!flows.contains(key)) {
            return FlowSettings("unknown", 10, 99)
        }
        return flows[key]!!
    }
}