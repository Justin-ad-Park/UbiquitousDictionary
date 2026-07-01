package com.example.ubiquitousdictionarymcp.dto;

import java.time.LocalDateTime;

public record TermView(
	Long id,
	String subdomain,
	String korean,
	String english,
	String description,
	String createdBy,
	LocalDateTime createdAt,
	String updatedBy,
	LocalDateTime updatedAt
) {
}
