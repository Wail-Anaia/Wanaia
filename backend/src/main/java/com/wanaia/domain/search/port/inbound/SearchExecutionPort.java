package com.wanaia.domain.search.port.inbound;

import com.wanaia.domain.search.dto.*;

import java.util.List;

public interface SearchExecutionPort {
    SearchResultPage search(SearchCriteria criteria);
    List<AutocompleteSuggestion> autocomplete(String query, String marketCode, int limit);
    SearchFacetDistribution getFacets(SearchCriteria criteria);
}
