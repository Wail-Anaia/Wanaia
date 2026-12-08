package com.wanaia.domain.review.service;

import com.wanaia.common.exception.ResourceNotFoundException;
import com.wanaia.domain.garage.dto.GarageVehicleDto;
import com.wanaia.domain.garage.port.inbound.GaragePort;
import com.wanaia.domain.review.dto.*;
import com.wanaia.domain.review.engine.OwnerInsightsAggregatorV1;
import com.wanaia.domain.review.model.ProductReview;
import com.wanaia.domain.review.model.ReviewStatus;
import com.wanaia.domain.review.model.ReviewVerificationStatus;
import com.wanaia.domain.review.port.inbound.ProductReviewPort;
import com.wanaia.domain.review.repository.ProductReviewRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductReviewService implements ProductReviewPort {

    private final ProductReviewRepository reviewRepository;
    private final GaragePort garagePort;
    private final OwnerInsightsAggregatorV1 insightsAggregator;

    public ProductReviewService(
        ProductReviewRepository reviewRepository,
        GaragePort garagePort,
        OwnerInsightsAggregatorV1 insightsAggregator
    ) {
        this.reviewRepository = reviewRepository;
        this.garagePort = garagePort;
        this.insightsAggregator = insightsAggregator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductReviewDto> getProductReviews(Long productId) {
        return reviewRepository.findByProductIdAndStatus(productId, ReviewStatus.PUBLISHED).stream()
            .map(this::toReviewDto)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerInsightsReportDto getProductInsights(Long productId) {
        List<ProductReview> reviews = reviewRepository.findByProductIdAndStatus(productId, ReviewStatus.PUBLISHED);
        return insightsAggregator.aggregate(productId, reviews);
    }

    @Override
    public ProductReviewDto submitReview(CreateReviewRequest request, Long userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to submit a review.");
        }

        ProductReview review = new ProductReview();
        review.setProductId(request.productId());
        review.setUserId(userId);
        review.setTitle(request.title());
        review.setHeadline(request.headline());
        review.setReviewText(request.reviewText());
        review.setPros(request.pros());
        review.setCons(request.cons());
        review.setOverallRating(request.overallRating());
        review.setReliabilityRating(request.reliabilityRating());
        review.setComfortRating(request.comfortRating());
        review.setPerformanceRating(request.performanceRating());
        review.setRealWorldConsumptionRating(request.realWorldConsumptionRating());
        review.setReportedConsumptionMetric(request.reportedConsumptionMetric());
        review.setOwnershipDurationMonths(request.ownershipDurationMonths());
        review.setMileageDrivenKm(request.mileageDrivenKm());
        review.setRecommended(request.isRecommended() == null || Boolean.TRUE.equals(request.isRecommended()));
        review.setStatus(ReviewStatus.PUBLISHED);

        // Verification Check via GaragePort (strict bounded context decoupling)
        ReviewVerificationStatus verStatus = ReviewVerificationStatus.COMMUNITY_MEMBER;
        Optional<GarageVehicleDto> verifiedVehicle = garagePort.findOwnedVehicleForProduct(
            userId,
            request.productId(),
            request.garageVehicleId()
        );

        if (verifiedVehicle.isPresent()) {
            verStatus = ReviewVerificationStatus.VERIFIED_OWNER;
            review.setGarageVehicleId(verifiedVehicle.get().id());
            review.setPassportId(verifiedVehicle.get().passportId());
        }

        review.setVerificationStatus(verStatus);
        ProductReview saved = reviewRepository.save(review);
        return toReviewDto(saved);
    }

    @Override
    public void deleteReview(Long reviewId, Long userId, boolean isAdmin) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user required to delete a review.");
        }

        ProductReview review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new ResourceNotFoundException("ProductReview", "id", reviewId));

        if (!review.getUserId().equals(userId) && !isAdmin) {
            throw new AccessDeniedException("Unauthorized to delete another user's review.");
        }

        review.setStatus(ReviewStatus.REMOVED);
        reviewRepository.save(review);
    }

    private ProductReviewDto toReviewDto(ProductReview r) {
        return new ProductReviewDto(
            r.getId(),
            r.getProductId(),
            r.getUserId(),
            r.getVerificationStatus(),
            r.getStatus(),
            r.getTitle(),
            r.getHeadline(),
            r.getReviewText(),
            r.getPros(),
            r.getCons(),
            r.getOverallRating(),
            r.getReliabilityRating(),
            r.getComfortRating(),
            r.getPerformanceRating(),
            r.getRealWorldConsumptionRating(),
            r.getReportedConsumptionMetric(),
            r.getOwnershipDurationMonths(),
            r.getMileageDrivenKm(),
            r.getHelpfulVotes(),
            r.isRecommended(),
            r.getCreatedAt()
        );
    }
}
