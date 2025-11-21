package ca.yorku.itec4020.catalogue_auction.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "catalogue_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CatalogueItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String itemName;

    @Column(length = 256)
    private String itemDescription;

    @Column(nullable = false)
    private int startingPrice;

    @Column(nullable = false)
    private int currentPrice;

    @Column(nullable = false)
    private int reservePrice;

    private Instant endTime;

    private boolean active;

    @Builder.Default
    private int regularShippingCost = 20;

    // Decoupled from user service: store ids/usernames instead of relationships
    private Long sellerId;
    private Long buyerId;

    @Column(name = "highest_bidder", length = 128)
    private String highestBidder;

    @NotNull
    @Enumerated(EnumType.STRING)
    private AuctionType auctionType;

    @Version
    private Long version;

    @Transient
    public long getRemainingSeconds() {
        if (endTime == null) return 0;
        long now = Instant.now().getEpochSecond();
        long end = endTime.getEpochSecond();
        return Math.max(0, end - now);
    }

    @PrePersist
    void init() {
        if (currentPrice == 0) currentPrice = startingPrice;
        if (!active) active = true;
        if (reservePrice < 0) reservePrice = 0;
        if (reservePrice > currentPrice) reservePrice = currentPrice;
    }
}

