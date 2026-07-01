package com.example.ubiquitousdictionarymcp.dto;

import java.util.List;

public record TermListResponse(
	boolean success,
	String message,
	int count,
	List<TermView> items
) {
}
