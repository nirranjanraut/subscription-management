package com.subsmgmt.dto;

import com.subsmgmt.entity.Subscriber.Gender;
import com.subsmgmt.entity.Subscriber.SubscriptionStatus;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SubscriberDto {

    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-\\s]{7,15}$", message = "Invalid phone number")
    private String phoneNumber;

    @Email(message = "Invalid email address")
    private String email;

    @NotNull(message = "Gender is required")
    private Gender gender;

    @NotNull(message = "Plan is required")
    private Long planId;

    private String planName;

    @NotNull(message = "Enrollment date is required")
    private LocalDate enrollmentDate;

    private LocalDate expiryDate;

    private SubscriptionStatus status;

    @NotNull(message = "Amount paid is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amountPaid;

    private Integer extensionDays = 0;

    private String notes;

    private Integer daysUntilExpiry;
}
