package com.wanaia.domain.comparison.port.inbound;

import com.wanaia.domain.comparison.dto.ComparisonRequest;
import com.wanaia.domain.comparison.dto.ProductComparisonResponse;

public interface ComparisonPort {
    ProductComparisonResponse compareProducts(ComparisonRequest request);
}
