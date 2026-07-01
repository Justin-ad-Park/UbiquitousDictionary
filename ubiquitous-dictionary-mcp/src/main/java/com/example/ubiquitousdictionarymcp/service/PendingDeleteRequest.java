package com.example.ubiquitousdictionarymcp.service;

import java.time.LocalDateTime;

// "아직 최종 삭제되지 않았지만, 확인 코드를 발급받아 대기 중인 요청"을 표현한다.
public record PendingDeleteRequest(
	Long termId,
	String requestedBy,
	String confirmationCode,
	LocalDateTime expiresAt
) {
}
