package com.example.VpBankMailOAuth2Token.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@Table(name = "outlook_subscription")
public class OutLookSubscription {
    @Id
    private String id;
    private String email;
    private String resource;
    private LocalDateTime expirationDateTime;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
    private String userId;
}
