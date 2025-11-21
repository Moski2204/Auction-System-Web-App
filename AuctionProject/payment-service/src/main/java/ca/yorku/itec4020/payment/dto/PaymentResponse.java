package ca.yorku.itec4020.payment.dto;

public record PaymentResponse(Long id, int amount, String cardHolderName, String cardExpiry,
                              Long itemId, String buyerUsername, boolean expedite) {}

