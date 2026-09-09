package com.wanaia.domain.search.repository;

import com.wanaia.domain.search.dto.AutocompleteSuggestion;
import com.wanaia.domain.search.dto.SearchCriteria;
import com.wanaia.domain.search.dto.SearchFacetDistribution;
import com.wanaia.domain.search.dto.SearchResultItemDto;

import java.util.List;

public interface SearchRepository {
    List<SearchResultItemDto> searchProducts(SearchCriteria criteria);
    List<AutocompleteSuggestion> autocomplete(String query, String marketCode, int limit);
    SearchFacetDistribution computeFacets(SearchCriteria criteria);
}
