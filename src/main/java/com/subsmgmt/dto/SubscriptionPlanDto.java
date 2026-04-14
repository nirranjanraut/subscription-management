package com.subsmgmt.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SubscriptionPlanDto {

    private Long id;

    @NotBlank(message = "Plan name is required")
    private String name;

    @NotNull(message = "Purchase cost is required")
    @DecimalMin(value = "0.01", message = "Cost must be greater than 0")
    private BigDecimal purchaseCost;

    @NotNull(message = "Duration days is required")
    @Min(value = 1, message = "Duration must be at least 1 day")
    private Integer durationDays;

    private String description;

    private Boolean active = true;

    private Boolean includeHoliday = false;
}
