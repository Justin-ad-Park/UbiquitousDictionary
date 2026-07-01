package com.example.ubiquitousdictionarymcp.service;

import com.example.ubiquitousdictionarymcp.domain.RevisionType;
import com.example.ubiquitousdictionarymcp.domain.UbiquitousTerm;
import com.example.ubiquitousdictionarymcp.domain.UbiquitousTermHistory;
import com.example.ubiquitousdictionarymcp.dto.DeleteExecutionResponse;
import com.example.ubiquitousdictionarymcp.dto.DeletePreparationResponse;
import com.example.ubiquitousdictionarymcp.dto.TermListResponse;
import com.example.ubiquitousdictionarymcp.dto.TermMutationResponse;
import com.example.ubiquitousdictionarymcp.dto.TermView;
import com.example.ubiquitousdictionarymcp.repository.UbiquitousTermHistoryRepository;
import com.example.ubiquitousdictionarymcp.repository.UbiquitousTermRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UbiquitousTermService {

	private final UbiquitousTermRepository termRepository;
	private final UbiquitousTermHistoryRepository historyRepository;
	// 삭제는 즉시 수행하지 않고, 별도 확인 단계를 거치도록 서비스로 분리했다.
	private final DeleteConfirmationService deleteConfirmationService;

	public UbiquitousTermService(
		UbiquitousTermRepository termRepository,
		UbiquitousTermHistoryRepository historyRepository,
		DeleteConfirmationService deleteConfirmationService
	) {
		this.termRepository = termRepository;
		this.historyRepository = historyRepository;
		this.deleteConfirmationService = deleteConfirmationService;
	}

	@Transactional(readOnly = true)
	public TermListResponse listBySubdomain(String subdomain) {
		var normalizedSubdomain = requireText(subdomain, "subdomain");
		var items = termRepository.findBySubdomainIgnoreCaseOrderByKoreanAsc(normalizedSubdomain)
			.stream()
			.map(this::toView)
			.toList();
		return new TermListResponse(true, "'" + normalizedSubdomain + "' 서브도메인 조회 결과입니다.", items.size(), items);
	}

	@Transactional(readOnly = true)
	public TermListResponse search(String keyword, String subdomain) {
		var normalizedKeyword = requireText(keyword, "keyword");
		List<TermView> items;

		if (hasText(subdomain)) {
			var normalizedSubdomain = subdomain.trim();
			items = termRepository
				.findBySubdomainIgnoreCaseAndKoreanContainingIgnoreCaseOrSubdomainIgnoreCaseAndEnglishContainingIgnoreCaseOrderByKoreanAsc(
					normalizedSubdomain,
					normalizedKeyword,
					normalizedSubdomain,
					normalizedKeyword
				)
				.stream()
				.map(this::toView)
				.toList();
			return new TermListResponse(
				true,
				"'" + normalizedSubdomain + "' 서브도메인에서 '" + normalizedKeyword + "' 검색 결과입니다.",
				items.size(),
				items
			);
		}

		items = termRepository
			.findByKoreanContainingIgnoreCaseOrEnglishContainingIgnoreCaseOrderBySubdomainAscKoreanAsc(
				normalizedKeyword,
				normalizedKeyword
			)
			.stream()
			.map(this::toView)
			.toList();

		return new TermListResponse(true, "'" + normalizedKeyword + "' 검색 결과입니다.", items.size(), items);
	}

	public TermMutationResponse register(
		String subdomain,
		String korean,
		String english,
		String description,
		String createdBy
	) {
		var normalizedSubdomain = requireText(subdomain, "subdomain");
		var normalizedKorean = requireText(korean, "korean");
		var normalizedEnglish = requireText(english, "english");
		var normalizedDescription = requireText(description, "description");
		var normalizedCreatedBy = requireText(createdBy, "createdBy");
		// 같은 서브도메인 안에서는 한국어/영어 용어가 각각 유일해야 한다.
		validateDuplicate(null, normalizedSubdomain, normalizedKorean, normalizedEnglish);

		var now = LocalDateTime.now();
		var term = termRepository.save(new UbiquitousTerm(
			normalizedSubdomain,
			normalizedKorean,
			normalizedEnglish,
			normalizedDescription,
			normalizedCreatedBy,
			now
		));
		saveHistory(term, RevisionType.CREATED, normalizedCreatedBy, now);

		return new TermMutationResponse(true, "유비쿼터스 언어가 등록되었습니다.", toView(term));
	}

	public TermMutationResponse update(
		Long id,
		String subdomain,
		String korean,
		String english,
		String description,
		String updatedBy
	) {
		if (id == null) {
			throw new IllegalArgumentException("id는 필수입니다.");
		}

		var term = getTerm(id);
		var nextSubdomain = hasText(subdomain) ? subdomain.trim() : term.getSubdomain();
		var nextKorean = hasText(korean) ? korean.trim() : term.getKorean();
		var nextEnglish = hasText(english) ? english.trim() : term.getEnglish();
		var nextDescription = hasText(description) ? description.trim() : term.getDescription();
		var normalizedUpdatedBy = requireText(updatedBy, "updatedBy");

		// 수정 시에도 최종 값 기준으로 중복을 다시 검사한다.
		validateDuplicate(id, nextSubdomain, nextKorean, nextEnglish);

		var now = LocalDateTime.now();
		term.update(nextSubdomain, nextKorean, nextEnglish, nextDescription, normalizedUpdatedBy, now);
		var saved = termRepository.save(term);
		saveHistory(saved, RevisionType.UPDATED, normalizedUpdatedBy, now);

		return new TermMutationResponse(true, "유비쿼터스 언어가 수정되었습니다.", toView(saved));
	}

	@Transactional(readOnly = true)
	public DeletePreparationResponse prepareDelete(Long id, String requestedBy) {
		if (id == null) {
			throw new IllegalArgumentException("id는 필수입니다.");
		}

		var normalizedRequestedBy = requireText(requestedBy, "requestedBy");
		var term = getTerm(id);
		// 1차 호출에서는 실제 삭제 대신, 확인 코드와 만료 시각만 발급한다.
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

	public DeleteExecutionResponse confirmDelete(Long id, String requestedBy, String confirmationCode) {
		if (id == null) {
			throw new IllegalArgumentException("id는 필수입니다.");
		}

		var normalizedRequestedBy = requireText(requestedBy, "requestedBy");
		var normalizedConfirmationCode = requireText(confirmationCode, "confirmationCode");
		var term = getTerm(id);

		// 같은 id에 대해 같은 요청자와 같은 확인 코드가 다시 들어와야 실제 삭제를 허용한다.
		if (!deleteConfirmationService.isValidConfirmation(id, normalizedRequestedBy, normalizedConfirmationCode)) {
			return new DeleteExecutionResponse(false, "삭제 확인 정보가 유효하지 않거나 만료되었습니다.", id, normalizedRequestedBy);
		}

		// 삭제 전 마지막 상태를 history에 남겨, 이후 감사 추적이 가능하게 한다.
		saveHistory(term, RevisionType.DELETED, normalizedRequestedBy, LocalDateTime.now());
		termRepository.delete(term);
		deleteConfirmationService.removePendingRequest(id);

		return new DeleteExecutionResponse(true, "유비쿼터스 언어가 삭제되었습니다.", id, normalizedRequestedBy);
	}

	private UbiquitousTerm getTerm(Long id) {
		// 삭제/수정처럼 id 기반 작업은 항상 실제 엔티티 존재 여부를 먼저 확인한다.
		return termRepository.findById(id)
			.orElseThrow(() -> new EntityNotFoundException("id=" + id + " 항목을 찾을 수 없습니다."));
	}

	private void validateDuplicate(Long currentId, String subdomain, String korean, String english) {
		// 자기 자신(currentId)은 제외하고 같은 한국어 용어가 있는지 검사한다.
		termRepository.findBySubdomainIgnoreCaseAndKoreanIgnoreCase(subdomain, korean)
			.filter(term -> !term.getId().equals(currentId))
			.ifPresent(term -> {
				throw new IllegalArgumentException("동일 서브도메인에 같은 한국어 용어가 이미 존재합니다.");
			});

		// 자기 자신(currentId)은 제외하고 같은 영어 용어가 있는지 검사한다.
		termRepository.findBySubdomainIgnoreCaseAndEnglishIgnoreCase(subdomain, english)
			.filter(term -> !term.getId().equals(currentId))
			.ifPresent(term -> {
				throw new IllegalArgumentException("동일 서브도메인에 같은 영어 용어가 이미 존재합니다.");
			});
	}

	private void saveHistory(UbiquitousTerm term, RevisionType revisionType, String changedBy, LocalDateTime changedAt) {
		// history는 변경 타입별로 "그 시점의 전체 스냅샷"을 남기는 용도다.
		historyRepository.save(new UbiquitousTermHistory(
			term.getId(),
			revisionType,
			term.getSubdomain(),
			term.getKorean(),
			term.getEnglish(),
			term.getDescription(),
			changedBy,
			changedAt
		));
	}

	private TermView toView(UbiquitousTerm term) {
		return new TermView(
			term.getId(),
			term.getSubdomain(),
			term.getKorean(),
			term.getEnglish(),
			term.getDescription(),
			term.getCreatedBy(),
			term.getCreatedAt(),
			term.getUpdatedBy(),
			term.getUpdatedAt()
		);
	}

	private String requireText(String value, String fieldName) {
		// 입력 검증과 trim을 한 곳에 모아, 메시지와 규칙을 일관되게 유지한다.
		if (!hasText(value)) {
			throw new IllegalArgumentException(fieldName + "는 필수입니다.");
		}
		return value.trim();
	}

	private boolean hasText(String value) {
		return value != null && !value.trim().isEmpty();
	}
}
