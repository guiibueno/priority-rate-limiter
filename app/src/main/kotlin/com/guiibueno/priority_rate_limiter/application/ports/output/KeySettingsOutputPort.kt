package com.guiibueno.priority_rate_limiter.application.ports.output

interface KeySettingsOutputPort {
    fun getCapacity(key: String) : Long
}