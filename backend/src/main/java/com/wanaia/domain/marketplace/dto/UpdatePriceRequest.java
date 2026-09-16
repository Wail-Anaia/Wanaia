package com.wanaia.domain.marketplace.dto;

import com.wanaia.domain.marketplace.model.PriceChangeReason;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdatePriceRequest(
    @NotNull(message = "New price is required")
    @DecimalMin(value = "1.0", message = "Price must be positive")
    BigDecimal newPrice,

    @NotNull(message = "Change reason is required")
    PriceChangeReason reason
) {}
