package org.n3gd0r.crm.gym.adapters.ports.in.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.n3gd0r.crm.gym.adapters.ports.in.web.WebMapper;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.ChangePasswordRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.request.LoginRequest;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.TokenResponse;
import org.n3gd0r.crm.gym.adapters.ports.in.web.security.JwtTokenService;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.usecase.user.UserAuthenticationUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;

@Tag(name = "Users")
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/{version}/users", version = "1.0")
public class UserController {
    private final UserAuthenticationUseCase authentication;
    private final JwtTokenService tokens;
    private final WebMapper mapper;

    @Operation(summary = "Log in and get a bearer token")
    @SecurityRequirements
    @PostMapping("/login")
    public TokenResponse login(@RequestBody @Valid LoginRequest request) {
        var user = authentication.login(new MatchProfile(request.username(), request.password()));
        var token = tokens.issue(user);
        long expiresIn = Duration.between(Instant.now(), token.getExpiresAt()).toSeconds();
        return new TokenResponse(token.getTokenValue(), "Bearer", Math.max(expiresIn, 0));
    }

    @Operation(summary = "Log out and discard the current bearer token on the client")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Change own password")
    @PreAuthorize("#request.username() == authentication.name")
    @PutMapping("/password")
    public ResponseEntity<Void> changeLogin(@RequestBody @Valid ChangePasswordRequest request) {
        authentication.changePassword(mapper.toCommand(request));
        return ResponseEntity.ok().build();
    }
}
