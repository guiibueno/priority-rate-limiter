package com.guiibueno.priority_rate_limiter.application.models

import java.math.BigDecimal

data class FlowSettings(
    val key: String,
    val weight: Int,
    val priority: Int
) {
    fun evaluateCapacity(bucketSize: Long) : BigDecimal {
        val maxCapacity = BigDecimal(bucketSize)
        val weight = BigDecimal(this.weight).divide(BigDecimal(100))
        val capacity = maxCapacity.multiply(weight).setScale(2)

        return capacity
    }
}