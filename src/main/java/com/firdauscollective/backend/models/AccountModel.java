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
@Table(name = "accounts")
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
    @Column(unique = true, length = 15)
    @Size(max = 15)
    private String phoneNumber;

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
    @Enumerated(EnumType.STRING)
    private OAuthProvider oAuthProvider;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;
}
