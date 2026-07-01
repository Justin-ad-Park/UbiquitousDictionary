package com.example.ubiquitousdictionarymcp.tool;

import com.example.ubiquitousdictionarymcp.dto.DeleteExecutionResponse;
import com.example.ubiquitousdictionarymcp.dto.DeletePreparationResponse;
import com.example.ubiquitousdictionarymcp.dto.TermListResponse;
import com.example.ubiquitousdictionarymcp.dto.TermMutationResponse;
import com.example.ubiquitousdictionarymcp.service.UbiquitousTermService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class UbiquitousDictionaryTool {

	private final UbiquitousTermService termService;

	public UbiquitousDictionaryTool(UbiquitousTermService termService) {
		this.termService = termService;
	}

	@Tool(
		name = "list_by_subdomain",
		description = "서브도메인에 등록된 전체 유비쿼터스 언어 목록을 조회합니다."
	)
	public TermListResponse listBySubdomain(
		@ToolParam(description = "조회할 서브도메인 이름", required = true) String subdomain
	) {
		return termService.listBySubdomain(subdomain);
	}

	@Tool(
		name = "search_terms",
		description = "한국어 또는 영어 컬럼에 포함된 키워드로 유비쿼터스 언어를 조회합니다."
	)
	public TermListResponse searchTerms(
		@ToolParam(description = "검색할 키워드", required = true) String keyword,
		@ToolParam(description = "선택적 서브도메인 필터", required = false) String subdomain
	) {
		return termService.search(keyword, subdomain);
	}

	@Tool(
		name = "register_term",
		description = "새로운 유비쿼터스 언어 항목을 등록하고 최초 이력을 저장합니다."
	)
	public TermMutationResponse registerTerm(
		@ToolParam(description = "서브도메인", required = true) String subdomain,
		@ToolParam(description = "한국어 용어", required = true) String korean,
		@ToolParam(description = "영어 용어", required = true) String english,
		@ToolParam(description = "용어 설명", required = true) String description,
		@ToolParam(description = "등록자", required = true) String createdBy
	) {
		return termService.register(subdomain, korean, english, description, createdBy);
	}

	@Tool(
		name = "update_term",
		description = "기존 유비쿼터스 언어 항목을 수정하고 수정 이력을 저장합니다."
	)
	public TermMutationResponse updateTerm(
		@ToolParam(description = "수정할 항목 id", required = true) Long id,
		@ToolParam(description = "변경할 서브도메인. 없으면 기존 값을 유지합니다.", required = false) String subdomain,
		@ToolParam(description = "변경할 한국어 용어. 없으면 기존 값을 유지합니다.", required = false) String korean,
		@ToolParam(description = "변경할 영어 용어. 없으면 기존 값을 유지합니다.", required = false) String english,
		@ToolParam(description = "변경할 설명. 없으면 기존 값을 유지합니다.", required = false) String description,
		@ToolParam(description = "수정자", required = true) String updatedBy
	) {
		return termService.update(id, subdomain, korean, english, description, updatedBy);
	}

	@Tool(
		name = "delete_term",
		description = "기존 항목 삭제를 처리합니다. 첫 호출은 confirmationCode를 발급하고, 사용자 확인 후 confirmationCode를 포함해 다시 호출해야 삭제됩니다."
	)
	public Object deleteTerm(
		@ToolParam(description = "삭제할 항목 id", required = true) Long id,
		@ToolParam(description = "삭제 요청자", required = true) String requestedBy,
		@ToolParam(description = "사용자 확인 후 다시 호출할 때 전달하는 confirmation code", required = false) String confirmationCode
	) {
		// confirmationCode가 없으면 "삭제 준비", 있으면 "삭제 확정" 단계로 분기한다.
		if (confirmationCode == null || confirmationCode.isBlank()) {
			return termService.prepareDelete(id, requestedBy);
		}
		return termService.confirmDelete(id, requestedBy, confirmationCode);
	}
}
