package com.wanaia.domain.review.repository;

import com.wanaia.domain.review.model.ProductReview;
import com.wanaia.domain.review.model.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    List<ProductReview> findByProductIdAndStatus(Long productId, ReviewStatus status);
    Page<ProductReview> findByProductIdAndStatus(Long productId, ReviewStatus status, Pageable pageable);
    List<ProductReview> findByUserId(Long userId);
    boolean existsByProductIdAndUserId(Long productId, Long userId);
}
