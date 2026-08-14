package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Authentication Response returning stateless JWT token and user identity.
 * Contains ZERO password hashes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private Long expiresInMs;

    private Long userId;

    private String uuid;

    private String email;

    private String fullName;

    private List<String> roles;
}
