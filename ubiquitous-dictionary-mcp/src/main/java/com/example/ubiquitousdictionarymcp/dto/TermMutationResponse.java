package com.example.ubiquitousdictionarymcp.dto;

public record TermMutationResponse(
	boolean success,
	String message,
	TermView item
) {
}
