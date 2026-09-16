package com.wanaia.domain.marketplace.engine;

import com.wanaia.domain.marketplace.dto.ListingQualityBreakdownDto;
import com.wanaia.domain.marketplace.model.MarketplaceListing;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class ListingQualityCalculatorV1 {

    public ListingQualityBreakdownDto calculateQuality(MarketplaceListing listing, int photoCount, int verifiedPhotoCount, boolean hasProvenance) {
        if (listing == null) {
            return new ListingQualityBreakdownDto(BigDecimal.ZERO, "BASIC", 0, 0, 0, 0, 0, List.of("Provide listing details"));
        }

        List<String> suggestions = new ArrayList<>();

        // 1. Media Score (max 25)
        int mediaScore = 0;
        if (photoCount >= 5) {
            mediaScore = 25;
        } else if (photoCount >= 3) {
            mediaScore = 18;
            suggestions.add("Add at least 5 photos (exterior, interior, engine) to maximize buyer engagement");
        } else if (photoCount >= 1) {
            mediaScore = 10;
            suggestions.add("Add more photos to increase listing visibility and buyer trust");
        } else {
            mediaScore = 0;
            suggestions.add("Add high-quality photos of your vehicle");
        }

        // 2. Specification Completeness (max 25)
        int specScore = 0;
        if (listing.getMileageKm() != null && listing.getMileageKm() > 0) specScore += 6;
        else suggestions.add("Specify exact vehicle odometer mileage");

        if (listing.getRegistrationYear() != null) {
            specScore += 4;
            if (listing.getRegistrationMonth() != null) specScore += 2;
        } else {
            suggestions.add("Provide vehicle first registration year and month");
        }

        if (listing.getExteriorColor() != null && !listing.getExteriorColor().isBlank()) specScore += 3;
        if (listing.getInteriorColor() != null && !listing.getInteriorColor().isBlank()) specScore += 3;
        if (listing.getCity() != null && !listing.getCity().isBlank()) specScore += 4;
        if (listing.getVinMasked() != null || listing.getVinHash() != null) specScore += 3;
        else suggestions.add("Add VIN number for vehicle history verification");

        // 3. Catalog Matching (max 20)
        int catalogMatchScore = (listing.getProductId() != null && listing.getProductId() > 0) ? 20 : 0;
        if (catalogMatchScore == 0) {
            suggestions.add("Link your listing to a verified WANAIA catalog model");
        }

        // 4. Description Richness (max 15)
        int descriptionScore = 0;
        String desc = listing.getDescription();
        if (desc != null) {
            int len = desc.trim().length();
            if (len >= 150) descriptionScore = 15;
            else if (len >= 50) {
                descriptionScore = 10;
                suggestions.add("Expand description with maintenance history, options, and reasons for selling");
            } else if (len > 0) {
                descriptionScore = 5;
                suggestions.add("Add a detailed description of the vehicle condition and maintenance");
            }
        } else {
            suggestions.add("Add a descriptive overview of the vehicle");
        }

        // 5. Trust & Verification (max 15)
        int trustScore = 0;
        if (Boolean.TRUE.equals(listing.getCertified())) trustScore += 8;
        if (verifiedPhotoCount > 0) trustScore += 4;
        if (hasProvenance) trustScore += 3;

        int totalScore = mediaScore + specScore + catalogMatchScore + descriptionScore + trustScore;
        BigDecimal finalScore = BigDecimal.valueOf(Math.min(100, Math.max(0, totalScore))).setScale(2, RoundingMode.HALF_UP);

        String tier;
        if (totalScore >= 80) tier = "HIGH";
        else if (totalScore >= 50) tier = "MEDIUM";
        else tier = "BASIC";

        return new ListingQualityBreakdownDto(
            finalScore,
            tier,
            mediaScore,
            specScore,
            catalogMatchScore,
            descriptionScore,
            trustScore,
            suggestions
        );
    }
}
