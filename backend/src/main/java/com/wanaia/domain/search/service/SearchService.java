package com.wanaia.domain.search.service;

import com.wanaia.domain.search.dto.*;
import com.wanaia.domain.search.port.inbound.SearchExecutionPort;
import com.wanaia.domain.search.ranking.SearchRankingAlgorithmV1;
import com.wanaia.domain.search.repository.SearchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SearchService implements SearchExecutionPort {

    private final SearchRepository searchRepository;
    private final SearchRankingAlgorithmV1 rankingAlgorithm;

    public SearchService(
        SearchRepository searchRepository,
        SearchRankingAlgorithmV1 rankingAlgorithm
    ) {
        this.searchRepository = searchRepository;
        this.rankingAlgorithm = rankingAlgorithm;
    }

    @Override
    public SearchResultPage search(SearchCriteria criteria) {
        long startTime = System.currentTimeMillis();

        SearchCriteria effectiveCriteria = (criteria != null)
            ? criteria
            : SearchCriteria.defaultCriteria(null, "MA");

        // 1. Retrieve Candidate Products from PostgreSQL with relevance scores
        List<SearchResultItemDto> rawResults = searchRepository.searchProducts(effectiveCriteria);

        // 2. Rank Candidates Deterministically using SearchRankingAlgorithmV1
        List<SearchResultItemDto> rankedResults = new ArrayList<>();
        for (SearchResultItemDto item : rawResults) {
            double finalScore = rankingAlgorithm.calculateRankScore(
                item.matchScore(),
                item.wanaiaScore(),
                item.localPrice(),
                effectiveCriteria.sortBy()
            );

            rankedResults.add(new SearchResultItemDto(
                item.productId(),
                item.slug(),
                item.brandName(),
                item.brandSlug(),
                item.modelName(),
                item.modelSlug(),
                item.variantName(),
                item.categoryCode(),
                item.bodyStyle(),
                item.releaseYear(),
                item.propulsionType(),
                item.transmissionType(),
                item.combinedPowerHp(),
                item.wltpConsumptionMetric(),
                item.electricRangeWltpKm(),
                item.seatCount(),
                item.bootCapacityLiters(),
                item.safetyRatingNcap(),
                item.localPrice(),
                item.currencyCode(),
                item.wanaiaScore(),
                finalScore,
                item.matchType()
            ));
        }

        // Sort descending by calculated rank score
        rankedResults.sort((a, b) -> Double.compare(b.matchScore(), a.matchScore()));

        // 3. Compute Pagination
        int totalElements = rankedResults.size();
        int pageSize = effectiveCriteria.size() > 0 ? effectiveCriteria.size() : 20;
        int pageNumber = Math.max(effectiveCriteria.page(), 0);
        int totalPages = (int) Math.ceil((double) totalElements / pageSize);

        int fromIndex = Math.min(pageNumber * pageSize, totalElements);
        int toIndex = Math.min(fromIndex + pageSize, totalElements);
        List<SearchResultItemDto> paginatedItems = (fromIndex < totalElements)
            ? rankedResults.subList(fromIndex, toIndex)
            : Collections.emptyList();

        // 4. Compute Dynamic Facets
        SearchFacetDistribution facets = searchRepository.computeFacets(effectiveCriteria);

        // 5. Metadata
        long executionTime = System.currentTimeMillis() - startTime;
        List<String> activeFilters = determineActiveFilters(effectiveCriteria);
        SearchExecutionMetadata metadata = new SearchExecutionMetadata(
            SearchRankingAlgorithmV1.VERSION,
            executionTime,
            effectiveCriteria.marketCode(),
            effectiveCriteria.locale(),
            activeFilters
        );

        return new SearchResultPage(
            paginatedItems,
            pageNumber,
            pageSize,
            totalElements,
            totalPages,
            facets,
            metadata
        );
    }

    @Override
    public List<AutocompleteSuggestion> autocomplete(String query, String marketCode, int limit) {
        return searchRepository.autocomplete(query, marketCode, limit);
    }

    @Override
    public SearchFacetDistribution getFacets(SearchCriteria criteria) {
        return searchRepository.computeFacets(criteria);
    }

    private List<String> determineActiveFilters(SearchCriteria criteria) {
        List<String> active = new ArrayList<>();
        if (criteria.categoryCode() != null) active.add("category:" + criteria.categoryCode());
        if (criteria.brandSlugs() != null && !criteria.brandSlugs().isEmpty()) active.add("brands:" + criteria.brandSlugs());
        if (criteria.bodyStyles() != null && !criteria.bodyStyles().isEmpty()) active.add("bodyStyles:" + criteria.bodyStyles());
        if (criteria.propulsionTypes() != null && !criteria.propulsionTypes().isEmpty()) active.add("propulsion:" + criteria.propulsionTypes());
        if (criteria.minPrice() != null) active.add("minPrice:" + criteria.minPrice());
        if (criteria.maxPrice() != null) active.add("maxPrice:" + criteria.maxPrice());
        if (criteria.minSeats() != null) active.add("minSeats:" + criteria.minSeats());
        return active;
    }
}
