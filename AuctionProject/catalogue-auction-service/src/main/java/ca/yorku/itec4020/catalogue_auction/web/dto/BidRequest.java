package ca.yorku.itec4020.catalogue_auction.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record BidRequest(
        @NotBlank String username,
        @Min(0) int amount
) {}

