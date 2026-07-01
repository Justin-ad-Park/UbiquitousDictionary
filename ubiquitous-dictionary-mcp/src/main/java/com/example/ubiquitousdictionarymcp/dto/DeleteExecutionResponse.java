package com.example.ubiquitousdictionarymcp.dto;

// 2차 삭제 요청 응답: 확인 성공/실패와 최종 삭제 결과를 반환한다.
public record DeleteExecutionResponse(
	boolean success,
	String message,
	Long termId,
	String deletedBy
) {
}
