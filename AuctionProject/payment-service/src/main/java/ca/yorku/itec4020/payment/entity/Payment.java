package ca.yorku.itec4020.payment.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference to item in catalogue-auction service
    @Column(nullable = false)
    private Long itemId;

    // Buyer identity (decoupled from user service)
    @Column(nullable = false, length = 128)
    private String buyerUsername;

    @Column(nullable = false)
    private int amount;

    @Column(name = "card_holder_name", length = 128)
    private String cardHolderName;

    @Column(name = "card_expiry", length = 7)
    private String cardExpiry;

    @Column
    private Boolean expedite;
}

