package com.bookworm.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AddressDtos {

    private AddressDtos() {
    }

    /** Same constraints as AddressInput in the OpenAPI spec. */
    public record AddressInput(
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @NotBlank @Size(max = 200) String addressLine1,
            @Size(max = 200) String addressLine2,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$") String pin,
            @NotBlank @Pattern(regexp = "^\\+[0-9]{1,3}$") String phoneCountryCode,
            @NotBlank @Pattern(regexp = "^[0-9]{6,14}$") String phoneNumber,
            @NotBlank @Size(max = 80) String state,
            @NotBlank @Size(max = 60) String country) {
    }

    public record AddressDto(
            Long id,
            String firstName,
            String lastName,
            String addressLine1,
            String addressLine2,
            String email,
            String city,
            String pin,
            String phoneCountryCode,
            String phoneNumber,
            String state,
            String country,
            boolean isDefault) {
    }
}
