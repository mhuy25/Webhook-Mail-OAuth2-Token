package com.example.VpBankMailOAuth2Token.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@Table(name = "user_refresh_token")
public class RefreshToken {
    @Id
    @GeneratedValue
    private Long id;

    private String msEmail;

    @Column(columnDefinition = "text")
    private String msAccessToken;

    private LocalDateTime msAccessTokenExpiredTime;

    @Column(columnDefinition = "text")
    private String msRefreshToken;

    private LocalDateTime msRefreshTokenExpiredTime;

    private LocalDateTime createdTime = LocalDateTime.now();

    private LocalDateTime lastActivityTime;
}
