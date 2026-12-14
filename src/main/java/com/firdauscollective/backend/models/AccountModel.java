package com.firdauscollective.backend.models;


import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.OAuthProvider;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "accounts", indexes = {
        @Index(name = "idx_account_email", unique = true, columnList = "email")
})
public class AccountModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    private boolean isVerified = true;

    @Setter
    @Column(unique = true, nullable = false, length = 100)
    @NotBlank(message = "Email is required!")
    @Size(min = 1, max = 100)
    private String email;

    @Setter
    private String passwordHash;

    @Setter
    @Enumerated(EnumType.STRING)
    private AccountRole role = AccountRole.CUSTOMER;

    @Setter
    @NotBlank(message = "Name is required!")
    @Size(min = 1, max = 100)
    @Column(length = 100)
    private String name;

    @Setter
    private String image;

    @Setter
    @Enumerated(EnumType.STRING)
    private OAuthProvider oAuthProvider;

    @OneToOne(orphanRemoval = true, mappedBy = "account", cascade = CascadeType.ALL)
    @JoinColumn(unique = true, nullable = false, name = "cart_id")
    private CartModel cart;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;
}
