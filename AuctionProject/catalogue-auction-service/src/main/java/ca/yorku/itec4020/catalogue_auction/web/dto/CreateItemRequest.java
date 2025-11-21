package ca.yorku.itec4020.catalogue_auction.web.dto;

import ca.yorku.itec4020.catalogue_auction.entity.AuctionType;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record CreateItemRequest(
        @NotBlank String itemName,
        @NotBlank String itemDescription,
        @Positive int startingPrice,
        @Min(0) int reservePrice,
        @NotNull AuctionType auctionType,
        @NotNull @Future @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime endTime
) {}
