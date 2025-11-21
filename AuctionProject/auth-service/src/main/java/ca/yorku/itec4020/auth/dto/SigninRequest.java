package ca.yorku.itec4020.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record SigninRequest(
        @NotBlank String username,
        @NotBlank String password
) {}

