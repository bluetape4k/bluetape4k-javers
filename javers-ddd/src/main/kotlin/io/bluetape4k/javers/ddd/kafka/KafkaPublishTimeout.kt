package io.bluetape4k.javers.ddd.kafka

import java.time.Duration
import java.util.concurrent.TimeUnit

internal data class KafkaPublishTimeout(
    val value: Long,
    val unit: TimeUnit,
)

/**
 * 검증된 Kafka publish timeout을 sub-millisecond 값의 손실 없이 변환합니다.
 *
 * 매우 큰 duration은 [Duration.toNanos]가 overflow하므로 millisecond 단위로 fallback합니다.
 */
internal fun Duration.toKafkaPublishTimeout(): KafkaPublishTimeout =
    try {
        KafkaPublishTimeout(toNanos(), TimeUnit.NANOSECONDS)
    } catch (_: ArithmeticException) {
        KafkaPublishTimeout(toMillis(), TimeUnit.MILLISECONDS)
    }
