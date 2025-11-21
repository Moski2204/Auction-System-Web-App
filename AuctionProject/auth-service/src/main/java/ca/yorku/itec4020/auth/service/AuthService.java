package ca.yorku.itec4020.auth.service;

import ca.yorku.itec4020.auth.dto.AuthResponse;
import ca.yorku.itec4020.auth.dto.SigninRequest;
import ca.yorku.itec4020.auth.dto.SignupRequest;
import ca.yorku.itec4020.auth.entity.User;
import ca.yorku.itec4020.auth.repository.UserRepository;
import ca.yorku.itec4020.auth.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    public AuthResponse signup(SignupRequest req) {
        if (users.existsByUsername(req.username())) {
            throw new IllegalArgumentException("Username already exists");
        }
        var u = User.builder()
                .username(req.username())
                .passwordHash(encoder.encode(req.password()))
                .role("USER")
                .enabled(true)
                .firstName(req.firstName())
                .lastName(req.lastName())
                .street(req.street())
                .streetNumber(req.streetNumber())
                .city(req.city())
                .country(req.country())
                .postalCode(req.postalCode())
                .build();
        users.save(u);
        String token = jwt.generate(u.getUsername(), u.getRole());
        return new AuthResponse(token, u.getId(), u.getUsername(), u.getRole());
    }

    public AuthResponse signin(SigninRequest req) {
        var u = users.findByUsername(req.username())
            .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        return new AuthResponse(jwt.generate(u.getUsername(), u.getRole()), u.getId(), u.getUsername(), u.getRole());
    }

    @Transactional
    public void resetPassword(String username, String newPassword) {
        var u = users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        u.setPasswordHash(encoder.encode(newPassword));
    }
}
