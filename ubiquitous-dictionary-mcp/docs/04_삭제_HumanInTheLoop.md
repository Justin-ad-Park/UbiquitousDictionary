# 삭제 Human In The Loop 흐름 설명

## 1. 목적

본 문서는 유비쿼터스 사전 MCP에서 삭제 요청이 들어왔을 때, 왜 한 번에 삭제하지 않고 Human In The Loop 절차를 거치는지와 그 내부 동작 방식을 설명한다.

특히 아래 내용을 이해하기 쉽게 정리하는 것이 목적이다.

- `delete_term` tool이 왜 2번 호출되는가
- `id`, `requestedBy`, `confirmationCode`가 각각 어떤 역할을 하는가
- `DeleteConfirmationService`가 실제로 무엇을 저장하고 검증하는가
- 최종 삭제 시 어떤 코드 경로를 타는가

## 2. 전체 개념

현재 삭제 기능은 "삭제 대상 식별"과 "삭제 확정"을 분리한다.

- `id`
  - 어떤 항목을 삭제할지 식별한다.
- `requestedBy`
  - 누가 삭제를 요청했는지 기록하고, 2차 확인 시 동일 요청자인지 검증한다.
- `confirmationCode`
  - 1차 삭제 요청 시 발급되는 일회성 확인 코드다.
  - 2차 요청에서 같은 코드가 다시 들어와야 실제 삭제가 수행된다.

즉, `id`만으로는 삭제 대상을 찾을 수 있지만, 현재 설계는 "실수로 바로 삭제하지 않도록" 추가 확인 단계를 강제한다.

## 3. 전체 흐름 다이어그램

```mermaid
sequenceDiagram
    participant User as "User / Codex"
    participant Tool as "UbiquitousDictionaryTool.deleteTerm"
    participant Service as "UbiquitousTermService"
    participant Confirm as "DeleteConfirmationService"
    participant Repo as "Repository"

    User->>Tool: "delete_term(id, requestedBy)"
    Tool->>Service: prepareDelete(id, requestedBy)
    Service->>Repo: findById(id)
    Repo-->>Service: term
    Service->>Confirm: createPendingRequest(id, requestedBy)
    Confirm-->>Service: confirmationCode, expiresAt
    Service-->>Tool: DeletePreparationResponse
    Tool-->>User: "확인 필요, confirmationCode 발급"

    User->>Tool: "delete_term(id, requestedBy, confirmationCode)"
    Tool->>Service: confirmDelete(id, requestedBy, confirmationCode)
    Service->>Repo: findById(id)
    Repo-->>Service: term
    Service->>Confirm: isValidConfirmation(id, requestedBy, confirmationCode)

    alt 유효한 확인 정보
        Confirm-->>Service: true
        Service->>Repo: delete(term)
        Service->>Confirm: removePendingRequest(id)
        Service-->>Tool: DeleteExecutionResponse(success=true)
        Tool-->>User: "삭제 완료"
    else 확인 정보 불일치 또는 만료
        Confirm-->>Service: false
        Service-->>Tool: DeleteExecutionResponse(success=false)
        Tool-->>User: "삭제 확인 정보가 유효하지 않거나 만료되었습니다."
    end
```

## 4. 코드 시작점

삭제 요청의 진입점은 [`UbiquitousDictionaryTool.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/tool/UbiquitousDictionaryTool.java:71) 의 `deleteTerm(...)` 이다.

```java
@Tool(
    name = "delete_term",
    description = "기존 항목 삭제를 처리합니다. 첫 호출은 confirmationCode를 발급하고, 사용자 확인 후 confirmationCode를 포함해 다시 호출해야 삭제됩니다."
)
public Object deleteTerm(Long id, String requestedBy, String confirmationCode) {
    if (confirmationCode == null || confirmationCode.isBlank()) {
        return termService.prepareDelete(id, requestedBy);
    }
    return termService.confirmDelete(id, requestedBy, confirmationCode);
}
```

이 메서드는 `confirmationCode` 유무로 두 가지 경로를 나눈다.

- `confirmationCode` 없음
  - 1차 삭제 요청으로 간주
  - `prepareDelete(...)` 호출
- `confirmationCode` 있음
  - 2차 삭제 확정 요청으로 간주
  - `confirmDelete(...)` 호출

즉, 삭제 API가 2개인 것이 아니라 하나의 tool이 "준비 단계"와 "실행 단계"를 모두 담당한다.

## 5. 1차 삭제 요청: 준비 단계

1차 호출은 [`UbiquitousTermService.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/service/UbiquitousTermService.java:141) 의 `prepareDelete(...)` 로 들어간다.

```java
public DeletePreparationResponse prepareDelete(Long id, String requestedBy) {
    if (id == null) {
        throw new IllegalArgumentException("id는 필수입니다.");
    }

    var normalizedRequestedBy = requireText(requestedBy, "requestedBy");
    var term = getTerm(id);
    var pending = deleteConfirmationService.createPendingRequest(id, normalizedRequestedBy);
    return new DeletePreparationResponse(
        true,
        "삭제 전 human-in-the-loop 확인이 필요합니다. confirmationCode를 사용자 확인 후 다시 전달하세요.",
        id,
        pending.confirmationCode(),
        pending.expiresAt(),
        toView(term)
    );
}
```

이 단계에서 하는 일은 4가지다.

1. `id`가 있는지 확인한다.
2. `requestedBy`가 비어 있지 않은지 확인한다.
3. 실제 삭제 대상이 존재하는지 조회한다.
4. 확인 코드와 만료 시각을 발급한다.

여기서는 실제 삭제가 일어나지 않는다.  
반환값은 "지울 준비가 되었고, 이 코드로 다시 확인해 달라"는 응답이다.

## 6. DeleteConfirmationService의 역할

실제 확인 코드 발급과 검증은 [`DeleteConfirmationService.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/service/DeleteConfirmationService.java:10) 가 맡는다.

### 6.1 메모리 저장 구조

```java
private static final long EXPIRATION_MINUTES = 10L;
private final Map<Long, PendingDeleteRequest> pendingDeletes = new ConcurrentHashMap<>();
```

- 확인 요청은 10분 동안만 유효하다.
- `pendingDeletes`는 `termId`를 key로 사용한다.
- value는 [`PendingDeleteRequest.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/service/PendingDeleteRequest.java:5) 에 정의된 삭제 대기 정보다.

`PendingDeleteRequest`에는 아래 정보가 담긴다.

- `termId`
- `requestedBy`
- `confirmationCode`
- `expiresAt`

즉, 이 서비스는 "어떤 항목에 대해 누가 삭제를 요청했고, 어떤 확인 코드를 언제까지 유효하게 둘 것인지"를 잠시 기억하는 역할을 한다.

추가로, 만료된 요청이 `removePendingRequest(...)` 없이 오래 남지 않도록 Spring Scheduler가 1분 간격으로 만료 요청을 주기 정리한다.

### 6.2 확인 코드 발급

```java
public PendingDeleteRequest createPendingRequest(Long termId, String requestedBy) {
    var now = LocalDateTime.now(clock);
    var request = new PendingDeleteRequest(
        termId,
        requestedBy,
        UUID.randomUUID().toString(),
        now.plusMinutes(EXPIRATION_MINUTES)
    );
    pendingDeletes.put(termId, request);
    return request;
}
```

이 메서드는 다음을 수행한다.

- 현재 시각을 기준으로 만료 시각을 계산한다.
- 랜덤한 `confirmationCode`를 만든다.
- `termId`별 삭제 대기 요청을 메모리에 저장한다.
- 생성된 요청 정보를 그대로 반환한다.

정리하면, 1차 삭제 요청은 DB 삭제가 아니라 "삭제 의사를 메모리에 임시 등록"하는 단계다.

## 7. 2차 삭제 요청: 실행 단계

사용자가 확인한 뒤 `confirmationCode`를 포함해 다시 호출하면 [`UbiquitousTermService.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/service/UbiquitousTermService.java:160) 의 `confirmDelete(...)` 가 실행된다.

```java
public DeleteExecutionResponse confirmDelete(Long id, String requestedBy, String confirmationCode) {
    if (id == null) {
        throw new IllegalArgumentException("id는 필수입니다.");
    }

    var normalizedRequestedBy = requireText(requestedBy, "requestedBy");
    var normalizedConfirmationCode = requireText(confirmationCode, "confirmationCode");
    var term = getTerm(id);

    if (!deleteConfirmationService.isValidConfirmation(id, normalizedRequestedBy, normalizedConfirmationCode)) {
        return new DeleteExecutionResponse(false, "삭제 확인 정보가 유효하지 않거나 만료되었습니다.", id, normalizedRequestedBy);
    }

    saveHistory(term, RevisionType.DELETED, normalizedRequestedBy, LocalDateTime.now());
    termRepository.delete(term);
    deleteConfirmationService.removePendingRequest(id);

    return new DeleteExecutionResponse(true, "유비쿼터스 언어가 삭제되었습니다.", id, normalizedRequestedBy);
}
```

이 단계는 다음 순서로 동작한다.

1. `id` 존재 여부 확인
2. `requestedBy`와 `confirmationCode` 공백 여부 확인
3. 삭제 대상 조회
4. 확인 정보 유효성 검증
5. 삭제 이력 저장
6. 실제 DB 삭제
7. 메모리에 남아 있던 pending 삭제 요청 제거

여기서 실제 삭제는 `termRepository.delete(term)` 에서 수행된다.

## 8. 확인 정보 검증 로직

확인 정보 검증은 `DeleteConfirmationService.isValidConfirmation(...)` 에 있다.

```java
public boolean isValidConfirmation(Long termId, String requestedBy, String confirmationCode) {
    var request = pendingDeletes.get(termId);

    if (request == null) {
        return false;
    }

    if (request.expiresAt().isBefore(LocalDateTime.now(clock))) {
        pendingDeletes.remove(termId);
        return false;
    }

    return request.requestedBy().equals(requestedBy)
        && request.confirmationCode().equals(confirmationCode);
}
```

이 메서드는 3가지를 본다.

1. `termId`에 대한 대기 요청이 존재하는가
2. 그 요청이 아직 만료되지 않았는가
3. 같은 `requestedBy`와 같은 `confirmationCode`가 다시 들어왔는가

즉, 아래 경우는 모두 삭제 실패다.

- 1차 요청 없이 바로 2차 요청한 경우
- 다른 사람이 같은 `id`로 삭제를 재시도한 경우
- 확인 코드가 틀린 경우
- 확인 코드가 만료된 경우

## 9. 상태 전이 다이어그램

```mermaid
stateDiagram-v2
    [*] --> Idle

    Idle --> PendingConfirmation: "delete_term(id, requestedBy)"
    PendingConfirmation --> Deleted: "delete_term(id, requestedBy, confirmationCode)\n[requestedBy/code valid]"
    PendingConfirmation --> Idle: "만료 또는 잘못된 code/requestedBy"
    Deleted --> [*]
```

이 다이어그램을 코드 관점으로 풀면 다음과 같다.

- `Idle`
  - 아직 삭제 대기 정보가 없는 상태
- `PendingConfirmation`
  - `pendingDeletes`에 `termId` 기준 요청이 저장된 상태
- `Deleted`
  - 이력 저장 후 실제 엔티티가 삭제된 상태

## 10. 왜 `id`만으로 삭제하지 않는가

이 설계는 기술적으로는 다소 무겁지만, 의도는 단순하다.

- `id`는 삭제 대상을 정확히 찾기 위한 값이다.
- 하지만 `id`만으로는 "정말 삭제를 확정할 것인가"를 표현하지 못한다고 본다.
- 그래서 현재 설계는 `requestedBy + confirmationCode`를 추가로 요구한다.

즉, 이 구조는 식별 문제보다 "실수 삭제 방지"에 초점을 둔다.

## 11. 장점과 trade-off

### 장점

- MCP 클라이언트가 실수로 바로 삭제하는 것을 줄일 수 있다.
- 같은 `id`라도 1차 요청자와 2차 확정자가 다른 경우를 막을 수 있다.
- 만료 시간을 둬서 오래된 확인 코드를 재사용하지 못하게 할 수 있다.

### trade-off

- 삭제가 1회 호출로 끝나지 않아 UX가 무거워진다.
- Codex처럼 대화 자체가 이미 확인 절차 역할을 하는 환경에서는 중복 보호처럼 느껴질 수 있다.
- 현재 구현은 메모리 기반이므로 서버 재시작 시 pending 삭제 요청이 사라진다.

## 12. 구현상 알아둘 점

- `pendingDeletes`는 `ConcurrentHashMap` 이므로 동시 접근에 대한 기본적인 안전성은 있다.
- pending 상태는 DB가 아니라 애플리케이션 메모리에 저장된다.
- `removePendingRequest(termId)` 는 삭제 완료 후 확인 코드를 재사용하지 못하게 하기 위한 cleanup이다.
- 만료된 요청은 스케줄러가 주기적으로 정리하므로, 삭제 확정이 오지 않은 abandoned 요청도 계속 쌓이지 않는다.
- `Clock` 주입을 사용하는 이유는 테스트에서 현재 시각을 제어하기 쉽게 하기 위해서다.

## 13. 요약

현재 삭제 Human In The Loop는 아래 한 문장으로 정리할 수 있다.

> `id`로 삭제 대상을 찾고, `requestedBy`와 `confirmationCode`로 삭제 확정을 다시 검증한 뒤, 이력 저장 후 실제 삭제를 수행하는 2단계 삭제 절차다.

삭제 흐름을 빠르게 기억하려면 아래 순서만 기억하면 된다.

1. 첫 호출: 삭제 준비, 확인 코드 발급
2. 두 번째 호출: 코드 검증
3. 검증 성공 시 이력 저장 후 삭제
4. pending 요청 제거

## 14. 삭제 스케줄 정리

현재 구현에서는 삭제 대기 요청이 메모리에 저장되므로, 사용자가 1차 삭제 요청만 하고 2차 확인을 하지 않으면 expired 요청이 남을 수 있다.

이를 방지하기 위해 [`DeleteConfirmationService.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/service/DeleteConfirmationService.java:59) 에서 Spring Scheduler를 사용해 주기적으로 만료 요청을 정리한다.

```java
@Scheduled(fixedDelay = 60_000)
void cleanupExpiredRequests() {
    var now = LocalDateTime.now(clock);
    pendingDeletes.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
}
```

이 스케줄의 의미는 다음과 같다.

- 1분마다 한 번씩 `pendingDeletes`를 순회한다.
- `expiresAt`이 현재 시각보다 이전인 요청은 map에서 제거한다.
- 따라서 삭제 확정이 오지 않은 abandoned 요청도 무한히 메모리에 쌓이지 않는다.

함께 알아둘 점은 다음과 같다.

- 실제 삭제가 완료된 요청은 스케줄러를 기다리지 않고 `removePendingRequest(termId)`로 즉시 제거된다.
- 스케줄러는 "삭제되지 않은 채 방치된 만료 요청"을 정리하는 보조 안전장치다.
- 스케줄링 활성화는 [`UbiquitousDictionaryMcpApplication.java`](/Users/justinpark/idea/AI/UbiquitousDictionary/ubiquitous-dictionary-mcp/src/main/java/com/example/ubiquitousdictionarymcp/UbiquitousDictionaryMcpApplication.java:6) 의 `@EnableScheduling` 으로 켜져 있다.
