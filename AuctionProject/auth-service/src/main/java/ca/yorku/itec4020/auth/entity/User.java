package ca.yorku.itec4020.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Column(length = 32)
    private String role;

    private boolean enabled;

    @Column(length = 64)
    private String firstName;

    @Column(length = 64)
    private String lastName;

    @Column(length = 128)
    private String street;

    @Column(length = 32)
    private Integer streetNumber;

    @Column(length = 64)
    private String city;

    @Column(length = 64)
    private String country;

    @Column(length = 16)
    private String postalCode;

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
        if (role == null) role = "USER";
        enabled = true;
    }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }
}

