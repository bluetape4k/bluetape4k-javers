package io.bluetape4k.javers.persistence.kafka.repository

import io.bluetape4k.support.requireGt
import java.time.Duration
import java.util.concurrent.TimeUnit

internal fun Duration.requirePositivePublishTimeout(parameterName: String = "publishTimeout"): Duration =
    requireGt(Duration.ZERO, parameterName)

internal data class KafkaPublishTimeout(
    val value: Long,
    val unit: TimeUnit,
)

/**
 * 검증된 Kafka publish timeout을 sub-millisecond 값의 손실 없이 변환합니다.
 *
 * 매우 큰 duration은 기존 [Duration.toMillis] 기반 구현이 허용하던 범위를 유지하기 위해
 * millisecond 단위로 fallback합니다.
 */
internal fun Duration.toKafkaPublishTimeout(): KafkaPublishTimeout =
    try {
        KafkaPublishTimeout(toNanos(), TimeUnit.NANOSECONDS)
    } catch (_: ArithmeticException) {
        KafkaPublishTimeout(toMillis(), TimeUnit.MILLISECONDS)
    }
