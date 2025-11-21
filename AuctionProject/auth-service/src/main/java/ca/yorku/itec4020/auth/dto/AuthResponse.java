package ca.yorku.itec4020.auth.dto;

public record AuthResponse(String token, Long userId, String username, String role) {}
