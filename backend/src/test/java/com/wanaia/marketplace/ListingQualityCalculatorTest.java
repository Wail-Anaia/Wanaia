package com.wanaia.marketplace;

import com.wanaia.domain.marketplace.dto.ListingQualityBreakdownDto;
import com.wanaia.domain.marketplace.engine.ListingQualityCalculatorV1;
import com.wanaia.domain.marketplace.model.MarketplaceListing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ListingQualityCalculatorTest {

    private final ListingQualityCalculatorV1 calculator = new ListingQualityCalculatorV1();

    @Test
    @DisplayName("Should score high quality for complete listing with 5+ photos and detailed description")
    void shouldScoreHighQualityForCompleteListing() {
        MarketplaceListing listing = new MarketplaceListing();
        listing.setProductId(1L);
        listing.setMileageKm(35000);
        listing.setRegistrationYear(2022);
        listing.setRegistrationMonth(5);
        listing.setExteriorColor("White");
        listing.setInteriorColor("Black");
        listing.setCity("Casablanca");
        listing.setVinMasked("JTMBF***1234");
        listing.setDescription("Toyota RAV4 Hybrid en parfait état. Première main achetée neuve chez Toyota Maroc. Entretien exclusif dans le réseau officiel. Pneus neufs et carnet complet disponible.");
        listing.setCertified(true);

        ListingQualityBreakdownDto result = calculator.calculateQuality(listing, 6, 4, true);

        assertNotNull(result);
        assertTrue(result.overallScore().compareTo(BigDecimal.valueOf(85)) >= 0, "Score should be >= 85 for complete certified listing");
        assertEquals("HIGH", result.qualityTier());
        assertEquals(25, result.mediaScore());
        assertEquals(25, result.specScore());
        assertEquals(20, result.catalogMatchScore());
        assertEquals(15, result.descriptionScore());
        assertTrue(result.trustScore() >= 10);
    }

    @Test
    @DisplayName("Should score basic tier with actionable recommendations for incomplete draft listing")
    void shouldScoreBasicTierWithRecommendationsForDraft() {
        MarketplaceListing listing = new MarketplaceListing();
        listing.setProductId(1L);
        listing.setCity("Rabat");

        ListingQualityBreakdownDto result = calculator.calculateQuality(listing, 0, 0, false);

        assertNotNull(result);
        assertTrue(result.overallScore().compareTo(BigDecimal.valueOf(50)) < 0);
        assertEquals("BASIC", result.qualityTier());
        assertEquals(0, result.mediaScore());
        assertFalse(result.improvementSuggestions().isEmpty(), "Should provide improvement suggestions");
    }
}
