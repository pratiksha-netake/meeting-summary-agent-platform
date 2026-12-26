package meeting_auth_service.meeting_auth_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import meeting_auth_service.meeting_auth_service.dto.ApiMessageResponse;
import meeting_auth_service.meeting_auth_service.dto.AuthResponse;
import meeting_auth_service.meeting_auth_service.dto.LoginRequest;
import meeting_auth_service.meeting_auth_service.dto.RefreshTokenRequest;
import meeting_auth_service.meeting_auth_service.dto.RegisterRequest;
import meeting_auth_service.meeting_auth_service.dto.UserProfileResponse;
import meeting_auth_service.meeting_auth_service.service.UserService;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "User registration, login, refresh token rotation, and profile APIs")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Register a new user account")
    @PostMapping("/register")
    public ResponseEntity<ApiMessageResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userService.register(request));
    }

    @Operation(summary = "Authenticate user and issue access + refresh tokens")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(userService.login(request));
    }

    @Operation(summary = "Rotate refresh token and issue a new access token")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {

        return ResponseEntity.ok(userService.refresh(request));
    }

    @Operation(summary = "Revoke refresh token and log out")
    @PostMapping("/logout")
    public ResponseEntity<ApiMessageResponse> logout(
            @Valid @RequestBody RefreshTokenRequest request) {

        return ResponseEntity.ok(userService.logout(request));
    }

    @Operation(summary = "Get the currently authenticated user's profile")
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(userService.getProfile(userId));
    }
}