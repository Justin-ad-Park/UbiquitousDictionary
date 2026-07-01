package com.example.ubiquitousdictionarymcp.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
/**
 * 삭제 요청의 1차 확인 상태를 메모리에 보관하고 검증하는 서비스다.
 *
 * <p>이 서비스는 termId별로 삭제 대기 요청을 저장한 뒤, 같은 요청자와 같은
 * confirmation code가 다시 들어왔을 때만 최종 삭제를 허용한다.
 * 또한 만료된 요청이 계속 남지 않도록 주기적으로 정리한다.
 */
public class DeleteConfirmationService {

	// 삭제 요청은 짧은 시간 동안만 유효하게 유지한다.
	private static final long EXPIRATION_MINUTES = 10L;

	private final Clock clock;
	// termId별로 "삭제 대기 상태"를 메모리에 보관한다.
	private final Map<Long, PendingDeleteRequest> pendingDeletes = new ConcurrentHashMap<>();

	public DeleteConfirmationService() {
		this(Clock.systemDefaultZone());
	}

	DeleteConfirmationService(Clock clock) {
		this.clock = clock;
	}

	/**
	 * 1차 삭제 요청에 대한 대기 정보를 생성하고 메모리에 저장한다.
	 *
	 * <p>반환값에는 이후 2차 삭제 확인에 사용할 confirmation code와 만료 시각이 포함된다.
	 */
	public PendingDeleteRequest createPendingRequest(Long termId, String requestedBy) {
		var now = LocalDateTime.now(clock);
		// 1차 삭제 요청 시 확인 코드와 만료 시각을 발급한다.
		var request = new PendingDeleteRequest(
			termId,
			requestedBy,
			UUID.randomUUID().toString(),
			now.plusMinutes(EXPIRATION_MINUTES)
		);
		pendingDeletes.put(termId, request);
		return request;
	}

	/**
	 * 전달받은 삭제 확인 정보가 현재 저장된 대기 요청과 일치하는지 검증한다.
	 *
	 * <p>termId, requestedBy, confirmationCode가 모두 맞아야 하며, 만료된 요청은
	 * 검증 실패로 처리하면서 즉시 제거한다.
	 */
	public boolean isValidConfirmation(Long termId, String requestedBy, String confirmationCode) {
		// termId 단위로 마지막 삭제 대기 요청을 조회한다.
		var request = pendingDeletes.get(termId);

		if (request == null) {
			return false;
		}

		// 만료된 요청은 즉시 폐기하고, 삭제도 실패로 처리한다.
		if (request.expiresAt().isBefore(LocalDateTime.now(clock))) {
			pendingDeletes.remove(termId);
			return false;
		}

		// 같은 termId에 대해, 같은 요청자와 같은 확인 코드가 다시 들어와야 최종 삭제를 허용한다.
		return request.requestedBy().equals(requestedBy)
			&& request.confirmationCode().equals(confirmationCode);
	}

	/**
	 * 만료된 삭제 대기 요청을 주기적으로 정리한다.
	 *
	 * <p>사용자가 1차 삭제 요청만 하고 더 진행하지 않은 경우에도 메모리에 stale 데이터가
	 * 계속 남지 않도록 백그라운드에서 cleanup한다.
	 */
	// 트래픽이 없더라도 만료된 삭제 대기 요청이 계속 남지 않게 주기적으로 정리한다.
	@Scheduled(fixedDelay = 60_000)
	void cleanupExpiredRequests() {
		var now = LocalDateTime.now(clock);
		pendingDeletes.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
	}

	/**
	 * 삭제가 완료된 termId의 대기 요청을 즉시 제거한다.
	 *
	 * <p>이미 처리한 confirmation code가 재사용되지 않도록 성공적인 삭제 직후 호출한다.
	 */
	public void removePendingRequest(Long termId) {
		// 삭제가 끝난 요청은 재사용되지 않도록 제거한다.
		pendingDeletes.remove(termId);
	}
}
