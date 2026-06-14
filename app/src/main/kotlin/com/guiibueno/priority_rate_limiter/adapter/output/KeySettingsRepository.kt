package com.guiibueno.priority_rate_limiter.adapter.output

import com.guiibueno.priority_rate_limiter.application.ports.output.KeySettingsOutputPort
import com.guiibueno.priority_rate_limiter.utils.Constants.NUMBER_60_AS_LONG
import org.springframework.stereotype.Component

@Component
class KeySettingsRepository : KeySettingsOutputPort {
    companion object {
        const val DEFAULT_BUCKET_CAPACITY = NUMBER_60_AS_LONG
    }

    override fun getCapacity(key: String): Long {
        return DEFAULT_BUCKET_CAPACITY
    }
}