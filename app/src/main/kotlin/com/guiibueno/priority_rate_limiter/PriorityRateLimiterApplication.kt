package com.guiibueno.priority_rate_limiter

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class PriorityRateLimiterApplication

fun main(args: Array<String>) {
	runApplication<PriorityRateLimiterApplication>(*args)
}
