package ca.yorku.itec4020.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Size(min=3, max=64) String username,
        @NotBlank @Size(min=8, max=128) String password,
        @NotBlank @Size(max=64) String firstName,
        @NotBlank @Size(max=64) String lastName,
        @NotBlank @Size(max=128) String street,
        @NotNull Integer streetNumber,
        @NotBlank @Size(max=64) String city,
        @NotBlank @Size(max=64) String country,
        @NotBlank @Size(max=16) String postalCode
) {}

