package com.guiibueno.priority_rate_limiter.adapter.config

import io.github.bucket4j.distributed.proxy.ProxyManager
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce
import io.lettuce.core.RedisURI
import io.lettuce.core.cluster.ClusterClientOptions
import io.lettuce.core.cluster.ClusterTopologyRefreshOptions
import io.lettuce.core.cluster.RedisClusterClient
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection
import io.lettuce.core.codec.ByteArrayCodec
import io.lettuce.core.codec.RedisCodec
import io.lettuce.core.codec.StringCodec
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration


@Configuration
public class RedisConfig {
    @Bean
    fun redisClusterClient(
        @Value("\${redis.host}") redisHost: String,
        @Value("\${redis.port}") redisPort: Int,
    ): RedisClusterClient {
        val redisUri = RedisURI.builder()
            .withHost(redisHost)
            .withPort(redisPort)
            .withSsl(false)
            .build()

        val client = RedisClusterClient.create(listOf(redisUri))

        val topologyRefreshOptions = ClusterTopologyRefreshOptions.builder()
            .enablePeriodicRefresh(Duration.ofSeconds(30))
            .adaptiveRefreshTriggersTimeout(Duration.ofSeconds(30))
            .build()

        client.setOptions(
            ClusterClientOptions.builder()
                .topologyRefreshOptions(topologyRefreshOptions)
                .build()
        )

        return client
    }

    @Bean
    fun redisConnection(
        redisClient: RedisClusterClient
        ) : StatefulRedisClusterConnection<String, ByteArray> {
        return redisClient.connect(
            RedisCodec.of(
                StringCodec.UTF8,
                ByteArrayCodec.INSTANCE
            )
        )
    }

    @Bean
    fun redisConnectionString(
        redisClient: RedisClusterClient
    ) : StatefulRedisClusterConnection<String, String> {
        return redisClient.connect()
    }

    @Bean
    fun lettuceBasedProxyManager(
        redisConnection: StatefulRedisClusterConnection<String, ByteArray>
    ): ProxyManager<String> {
        return Bucket4jLettuce
            .casBasedBuilder(redisConnection)
            .build()
    }
}