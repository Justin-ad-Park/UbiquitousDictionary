package com.example.ubiquitousdictionarymcp.repository;

import com.example.ubiquitousdictionarymcp.domain.UbiquitousTerm;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UbiquitousTermRepository extends JpaRepository<UbiquitousTerm, Long> {

	List<UbiquitousTerm> findBySubdomainIgnoreCaseOrderByKoreanAsc(String subdomain);

	List<UbiquitousTerm> findByKoreanContainingIgnoreCaseOrEnglishContainingIgnoreCaseOrderBySubdomainAscKoreanAsc(
		String koreanKeyword,
		String englishKeyword
	);

	List<UbiquitousTerm> findBySubdomainIgnoreCaseAndKoreanContainingIgnoreCaseOrSubdomainIgnoreCaseAndEnglishContainingIgnoreCaseOrderByKoreanAsc(
		String subdomainForKorean,
		String koreanKeyword,
		String subdomainForEnglish,
		String englishKeyword
	);

	Optional<UbiquitousTerm> findBySubdomainIgnoreCaseAndKoreanIgnoreCase(String subdomain, String korean);

	Optional<UbiquitousTerm> findBySubdomainIgnoreCaseAndEnglishIgnoreCase(String subdomain, String english);
}
