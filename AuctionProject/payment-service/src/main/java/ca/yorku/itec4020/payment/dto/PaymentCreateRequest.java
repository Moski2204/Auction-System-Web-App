package ca.yorku.itec4020.payment.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PaymentCreateRequest(
        @NotNull Long itemId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank String cardHolderName,
        @NotBlank String cardNumber,
        @NotBlank String cardExpiry,
        @NotBlank String cvv,
        Boolean expedite
) {}

