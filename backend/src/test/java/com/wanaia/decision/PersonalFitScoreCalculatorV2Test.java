package com.wanaia.decision;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanaia.domain.decision.calculator.AlgorithmVersion;
import com.wanaia.domain.decision.calculator.PersonalFitScoreCalculatorV2;
import com.wanaia.domain.decision.model.PersonalFitScoreInput;
import com.wanaia.domain.decision.model.PersonalFitScoreOutput;
import com.wanaia.domain.profile.model.MobilityProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class PersonalFitScoreCalculatorV2Test {

    private PersonalFitScoreCalculatorV2 calculator;

    @BeforeEach
    void setUp() {
        calculator = new PersonalFitScoreCalculatorV2(new ObjectMapper());
    }

    @Test
    @DisplayName("V2: Vehicle violating hard constraints must be strictly marked ineligible with 0 fit score")
    void shouldMarkIneligibleWhenHardConstraintViolated() {
        MobilityProfile profile = new MobilityProfile(1L, "MA", "MAD", BigDecimal.valueOf(300000.00));
        profile.setTypicalPassengerCount(5);

        // Vehicle exceeding budget (450,000 > 300,000)
        PersonalFitScoreInput input = new PersonalFitScoreInput(
            1L, "Luxury Variant", "SUV", "ICE", BigDecimal.valueOf(450000.00),
            7.5, 5, 2, 500, 80.0, 8.5, profile
        );

        PersonalFitScoreOutput output = calculator.calculate(input);

        assertNotNull(output);
        assertEquals(AlgorithmVersion.PERSONAL_FIT_V2, output.algorithmVersion());
        assertFalse(output.meetsHardConstraints(), "Candidate must be ineligible");
        assertTrue(output.violatedHardConstraints().contains("BUDGET_CEILING_EXCEEDED"));
        assertEquals(0, output.fitScoreValue().compareTo(BigDecimal.ZERO), "Ineligible candidate must receive 0.00 fit score");
        assertFalse(output.reasonsWhyDoesNotFit().isEmpty());
    }

    @Test
    @DisplayName("V2: Vehicle meeting all hard constraints is eligible and receives preference-weighted score")
    void shouldMarkEligibleAndScoreWhenCompliant() {
        MobilityProfile profile = new MobilityProfile(2L, "MA", "MAD", BigDecimal.valueOf(500000.00));
        profile.setTypicalPassengerCount(4);
        profile.setHasHomeCharging(true);

        PersonalFitScoreInput input = new PersonalFitScoreInput(
            2L, "Compliant SUV", "SUV", "HEV", BigDecimal.valueOf(415000.00),
            5.7, 5, 2, 580, 88.0, 8.1, profile
        );

        PersonalFitScoreOutput output = calculator.calculate(input);

        assertNotNull(output);
        assertTrue(output.meetsHardConstraints());
        assertTrue(output.violatedHardConstraints().isEmpty());
        assertTrue(output.fitScoreValue().compareTo(BigDecimal.valueOf(70.00)) > 0);
        assertFalse(output.reasonsWhyFits().isEmpty());
    }
}
