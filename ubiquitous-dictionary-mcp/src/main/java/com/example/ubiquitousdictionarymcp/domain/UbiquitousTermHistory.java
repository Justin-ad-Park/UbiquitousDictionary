package com.example.ubiquitousdictionarymcp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "ubiquitous_term_history")
public class UbiquitousTermHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long historyId;

	@Column(name = "term_id", nullable = false)
	private Long termId;

	@Enumerated(EnumType.STRING)
	@Column(name = "revision_type", nullable = false, length = 20)
	private RevisionType revisionType;

	@Column(nullable = false, length = 100)
	private String subdomain;

	@Column(nullable = false, length = 100)
	private String korean;

	@Column(nullable = false, length = 100)
	private String english;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(name = "changed_by", nullable = false, length = 100)
	private String changedBy;

	@Column(name = "changed_at", nullable = false)
	private LocalDateTime changedAt;

	protected UbiquitousTermHistory() {
	}

	public UbiquitousTermHistory(
		Long termId,
		RevisionType revisionType,
		String subdomain,
		String korean,
		String english,
		String description,
		String changedBy,
		LocalDateTime changedAt
	) {
		// history row는 변경 이벤트 한 건이 아니라, 그 시점 용어의 전체 상태 스냅샷이다.
		this.termId = termId;
		this.revisionType = revisionType;
		this.subdomain = subdomain;
		this.korean = korean;
		this.english = english;
		this.description = description;
		this.changedBy = changedBy;
		this.changedAt = changedAt;
	}
}
