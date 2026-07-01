package com.example.ubiquitousdictionarymcp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "ubiquitous_term")
public class UbiquitousTerm {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String subdomain;

	@Column(nullable = false, length = 100)
	private String korean;

	@Column(nullable = false, length = 100)
	private String english;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(name = "created_by", nullable = false, length = 100)
	private String createdBy;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_by", nullable = false, length = 100)
	private String updatedBy;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected UbiquitousTerm() {
	}

	public UbiquitousTerm(
		String subdomain,
		String korean,
		String english,
		String description,
		String createdBy,
		LocalDateTime createdAt
	) {
		this.subdomain = subdomain;
		this.korean = korean;
		this.english = english;
		this.description = description;
		this.createdBy = createdBy;
		this.createdAt = createdAt;
		this.updatedBy = createdBy;
		this.updatedAt = createdAt;
	}

	public void update(
		String subdomain,
		String korean,
		String english,
		String description,
		String updatedBy,
		LocalDateTime updatedAt
	) {
		// 수정은 부분 변경이 아니라, 서비스가 계산한 "다음 전체 상태"를 통째로 반영한다.
		this.subdomain = subdomain;
		this.korean = korean;
		this.english = english;
		this.description = description;
		this.updatedBy = updatedBy;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public String getSubdomain() {
		return subdomain;
	}

	public String getKorean() {
		return korean;
	}

	public String getEnglish() {
		return english;
	}

	public String getDescription() {
		return description;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public String getUpdatedBy() {
		return updatedBy;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}
}
