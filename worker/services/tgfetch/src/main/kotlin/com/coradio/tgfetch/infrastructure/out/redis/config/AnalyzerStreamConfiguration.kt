package com.coradio.tgfetch.infrastructure.out.redis.config

import com.coradio.tgfetch.infrastructure.out.redis.consumer.AnalyzerStreamConsumer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.connection.stream.Consumer
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.ReadOffset
import org.springframework.data.redis.connection.stream.StreamOffset
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import java.time.Duration

@Configuration
class AnalyzerStreamConfiguration(
    private val properties: AnalyzerRedisProperties
) {

    @Bean
    fun analyzerStreamListenerContainer(
        connectionFactory: RedisConnectionFactory,
        consumer: AnalyzerStreamConsumer
    ): StreamMessageListenerContainer<
            String,
            MapRecord<String, String, String>
            > {

        val options =
            StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                .builder()
                .pollTimeout(Duration.ofSeconds(1))
                .batchSize(10)
                .build()

        return StreamMessageListenerContainer.create(
            connectionFactory,
            options
        ).also { container ->
            container.receive(
                Consumer.from(
                    properties.response.consumerGroup,
                    properties.response.consumerName
                ),
                StreamOffset.create(
                    properties.response.stream,
                    ReadOffset.lastConsumed()
                ),
                consumer
            )
        }
    }
}