package com.wanaia.domain.review.port.inbound;

import com.wanaia.domain.review.dto.*;
import java.util.List;

public interface ProductReviewPort {
    List<ProductReviewDto> getProductReviews(Long productId);
    OwnerInsightsReportDto getProductInsights(Long productId);
    ProductReviewDto submitReview(CreateReviewRequest request, Long userId);
    void deleteReview(Long reviewId, Long userId, boolean isAdmin);
}
