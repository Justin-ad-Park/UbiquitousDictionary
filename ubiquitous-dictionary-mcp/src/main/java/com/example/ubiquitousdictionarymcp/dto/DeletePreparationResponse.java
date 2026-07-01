package com.example.ubiquitousdictionarymcp.dto;

import java.time.LocalDateTime;

// 1차 삭제 요청 응답: 아직 삭제는 하지 않았고, 최종 확인에 필요한 정보만 반환한다.
public record DeletePreparationResponse(
	boolean success,
	String message,
	Long termId,
	String confirmationCode,
	LocalDateTime expiresAt,
	TermView item
) {
}
