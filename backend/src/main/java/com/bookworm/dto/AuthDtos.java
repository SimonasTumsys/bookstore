package com.bookworm.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record LoginResponse(String token, Instant expiresAt, MemberDto member) {
    }

    public record MemberDto(
            Long id,
            String type,
            String role,
            List<String> entitlements,
            String firstName,
            String lastName,
            String email,
            int cartItemCount,
            int giftPoints) {
    }

    public record GiftPointsDto(int balance, int rupeesPerPoint) {
    }
}
