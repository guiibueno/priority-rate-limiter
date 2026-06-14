package com.guiibueno.priority_rate_limiter.adapter.config

import io.github.bucket4j.distributed.proxy.ProxyManager
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce
import io.lettuce.core.RedisClient
import io.lettuce.core.RedisURI
import io.lettuce.core.api.StatefulRedisConnection
import io.lettuce.core.codec.ByteArrayCodec
import io.lettuce.core.codec.RedisCodec
import io.lettuce.core.codec.StringCodec
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration


@Configuration
public class RatelimiterConfig {
    @Bean
    fun redisClient(
        @Value("\${redis.host}") redisHost: String,
        @Value("\${redis.port}") redisPort: Int,
    ) : RedisClient {
        return RedisClient.create(
            RedisURI.builder()
            .withHost(redisHost)
            .withPort(redisPort)
            .withSsl(false)
            .build());
    }

    @Bean
    fun redisConnection(
        redisClient: RedisClient
    ) : StatefulRedisConnection<String, ByteArray> {
        return redisClient.connect(
            RedisCodec.of(
                StringCodec.UTF8,
                ByteArrayCodec.INSTANCE
            )
        )
    }

    @Bean
    fun redisConnectionString(
        redisClient: RedisClient
    ) : StatefulRedisConnection<String, String> {
        return redisClient.connect()
    }

    @Bean
    fun lettuceBasedProxyManager(
        redisConnection: StatefulRedisConnection<String, ByteArray>
    ): ProxyManager<String> {
        return Bucket4jLettuce
            .casBasedBuilder(redisConnection)
            .build()
    }
}