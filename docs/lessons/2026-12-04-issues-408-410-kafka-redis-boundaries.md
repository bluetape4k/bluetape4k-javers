# Kafka·Redis 경계의 성공 조건

## Context

Kafka snapshot projector와 Lettuce CDO repository는 외부 시스템의 batch 결과를
JaVers projection/head 상태로 반영한다. caller-owned Kafka consumer는 다른 topic을
함께 구독할 수 있고, Lettuce `EXEC`는 전체 transaction을 실행한 뒤에도 개별
command 오류를 결과 항목으로 반환할 수 있다.

## Decision or Finding

- projector는 projection 대상 topic이 아닌 record를 decode·저장·commit하기 전에
  fail-closed한다.
- Kafka offset은 zero-arg commit에 맡기지 않고 대상 topic의 partition별 마지막
  offset을 명시적으로 commit한다.
- `subscribeOnStart` 경로의 replay는 assignment가 관찰되기 전 empty poll을 idle로
  세지 않으며, assignment가 계속 준비되지 않으면 무한 대기 대신 명확히 실패한다.
- Lettuce `EXEC`는 discard 여부, response cardinality, command-level `Throwable`을
  모두 확인한다. 실패 시 JaVers head를 advance하지 않고 pending commit marker를
  남겨, 부분적으로 기록된 sequence가 재시작 시 head로 복원되지 않게 한다. 정상
  transaction은 complete marker로 먼저 확정한 뒤 marker 삭제를 best-effort로 수행한다.

## Outcome

mixed-topic projection, 첫 assignment 전 empty poll, `EXEC` 내부 command 오류가
각각 회귀 테스트로 고정되었다. Redis command 오류가 이미 실행한 이전 command를
되돌리지는 않으므로, pending marker가 남은 repository는 실패한 commit을 head로
사용하지 않는다. complete marker가 기록된 정상 commit은 marker 삭제가 지연되어도
head 복원을 막지 않는다. 호출자는 실패 후 partial data 복구·재투영 절차를 별도로
운영하고, 복구가 끝난 뒤 pending marker를 정리해야 한다.

## Verification

- `:javers-persistence-kafka:test`: 53 tests, failures 0
- `:javers-persistence-redis:test`: 90 tests, failures 0
- `detekt`, `checkKotlinAbi`, `build -x test`, public ABI fixture: 통과

## Future Guidance

새 Kafka projector 경로는 record topic 경계와 명시적 offset map을 함께 검토한다.
새 Lettuce transaction 경로는 `EXEC` 호출 예외뿐 아니라 반환된 `TransactionResult`
항목, pending marker, 재시작 후 head/sequence 전이를 함께 검증한다. Testcontainers 기반
Kafka·Redis 검증은 동시에 실행하지 않는다.
