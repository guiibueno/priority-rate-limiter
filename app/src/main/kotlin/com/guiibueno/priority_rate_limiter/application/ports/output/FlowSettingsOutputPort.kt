package com.guiibueno.priority_rate_limiter.application.ports.output

import com.guiibueno.priority_rate_limiter.application.models.FlowSettings

interface FlowSettingsOutputPort {
    fun get() : List<FlowSettings>
    fun getByKey(key: String) : FlowSettings
}