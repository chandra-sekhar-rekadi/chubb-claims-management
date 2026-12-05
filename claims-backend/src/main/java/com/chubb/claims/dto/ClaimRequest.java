package com.chubb.claims.dto;

import com.chubb.claims.domain.NatureOfLoss;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

//Every field is mandatory.
public record ClaimRequest(
        @NotBlank(message = "policyNumber is required") @Size(max = 20) 
        String policyNumber,
        @NotNull(message = "lossDate is required") 
        LocalDate lossDate,
        @NotBlank(message = "lossTime is required")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "lossTime must be HH:mm") 
        String lossTime,
        @NotNull(message = "natureOfLoss is required (FIRE, ACCIDENT, LEAKAGE, SHORTAGE)") 
        NatureOfLoss natureOfLoss,
        @NotBlank(message = "lossLocation is required") @Size(max = 200)
        String lossLocation,
        @NotBlank(message = "remarks is required") @Size(max = 1000) 
        String remarks,
        @NotBlank(message = "contactNumber is required")
        @Pattern(regexp = "^[0-9]{10}$", message = "contactNumber must be 10 digits") 
        String contactNumber,
        @NotNull(message = "approxLossAmount is required")
        @DecimalMin(value = "0.01", message = "approxLossAmount must be greater than 0")
        @Digits(integer = 12, fraction = 2, message = "approxLossAmount has too many digits")
        BigDecimal approxLossAmount) { }
