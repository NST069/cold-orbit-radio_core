package com.coradio.tgfetch.infrastructure.out.redis.consumer

import org.springframework.context.SmartLifecycle
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import org.springframework.stereotype.Component

@Component
class AnalyzerStreamStartup(
    private val initializer: AnalyzerStreamInitializer,
    private val container: StreamMessageListenerContainer<  String,   MapRecord<String, String, String>>
) : SmartLifecycle {

    private var running = false

    override fun start() {
        if (running) return

        initializer.initialize()
        container.start()

        running = true
    }

    override fun stop() {
        container.stop()
        running = false
    }

    override fun stop(callback: Runnable) {
        stop()
        callback.run()
    }

    override fun isRunning(): Boolean = running

    override fun isAutoStartup(): Boolean = true

    override fun getPhase(): Int = 0
}