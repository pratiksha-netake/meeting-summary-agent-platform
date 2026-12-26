package meeting_auth_service.meeting_auth_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import meeting_auth_service.meeting_auth_service.dto.ApiMessageResponse;
import meeting_auth_service.meeting_auth_service.dto.AuthResponse;
import meeting_auth_service.meeting_auth_service.dto.LoginRequest;
import meeting_auth_service.meeting_auth_service.dto.RefreshTokenRequest;
import meeting_auth_service.meeting_auth_service.dto.RegisterRequest;
import meeting_auth_service.meeting_auth_service.dto.UserProfileResponse;
import meeting_auth_service.meeting_auth_service.exception.EmailAlreadyExistsException;
import meeting_auth_service.meeting_auth_service.exception.InvalidTokenException;
import meeting_auth_service.meeting_auth_service.model.RefreshToken;
import meeting_auth_service.meeting_auth_service.model.User;
import meeting_auth_service.meeting_auth_service.repository.RefreshTokenRepository;
import meeting_auth_service.meeting_auth_service.repository.UserRepository;
import meeting_auth_service.meeting_auth_service.security.JwtUtil;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                authenticationManager,
                jwtUtil,
                604800000L
        );
    }

    @Test
    void register_shouldCreateUserWithNormalizedEmailAndEncodedPassword() {
        RegisterRequest request = new RegisterRequest(
                "  John Doe  ",
                "  JOHN@EXAMPLE.COM  ",
                "Password123"
        );

        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");

        ApiMessageResponse result = userService.register(request);

        assertEquals("User registered successfully", result.message());
        verify(userRepository).save(argThat(user ->
                "John Doe".equals(user.getFullName())
                        && "john@example.com".equals(user.getEmail())
                        && "hashed-password".equals(user.getPassword())
        ));
    }

    @Test
    void register_shouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("John Doe", "john@example.com", "Password123");
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        EmailAlreadyExistsException ex = assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.register(request)
        );

        assertEquals("Email already exists", ex.getMessage());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_shouldAuthenticateAndIssueTokenPair() {
        LoginRequest request = new LoginRequest("john@example.com", "Password123");

        User user = new User();
        user.setId(1L);
        user.setFullName("John Doe");
        user.setEmail("john@example.com");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("john@example.com", null));
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(jwtUtil.generateAccessToken(1L, "john@example.com")).thenReturn("test-jwt-token");
        when(jwtUtil.getAccessExpirationMs()).thenReturn(900000L);

        AuthResponse response = userService.login(request);

        assertEquals("test-jwt-token", response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(1L, response.userId());
        assertEquals("John Doe", response.fullName());
        assertEquals("john@example.com", response.email());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_shouldRejectInvalidCredentials() {
        LoginRequest request = new LoginRequest("john@example.com", "WrongPassword");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> userService.login(request));

        verify(jwtUtil, never()).generateAccessToken(anyLong(), anyString());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void refresh_shouldRotateValidToken() {
        User user = new User();
        user.setId(1L);
        user.setFullName("John Doe");
        user.setEmail("john@example.com");

        RefreshToken stored = new RefreshToken(user, "any-hash", Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));
        when(jwtUtil.generateAccessToken(1L, "john@example.com")).thenReturn("new-jwt-token");
        when(jwtUtil.getAccessExpirationMs()).thenReturn(900000L);

        AuthResponse response = userService.refresh(new RefreshTokenRequest("raw-refresh-token"));

        assertTrue(stored.isRevoked());
        assertEquals("new-jwt-token", response.accessToken());
        assertNotNull(response.refreshToken());
    }

    @Test
    void refresh_shouldRevokeAllUserTokensWhenRevokedTokenIsReused() {
        User user = new User();
        user.setId(1L);

        RefreshToken revoked = new RefreshToken(user, "any-hash", Instant.now().plusSeconds(3600));
        revoked.setRevoked(true);

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));

        assertThrows(InvalidTokenException.class,
                () -> userService.refresh(new RefreshTokenRequest("stolen-token")));

        verify(refreshTokenRepository).revokeAllByUserId(1L);
    }

    @Test
    void logout_shouldRevokeToken() {
        User user = new User();
        user.setId(1L);
        RefreshToken stored = new RefreshToken(user, "any-hash", Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        ApiMessageResponse response = userService.logout(new RefreshTokenRequest("raw-refresh-token"));

        assertTrue(stored.isRevoked());
        assertEquals("Logged out successfully", response.message());
        verify(refreshTokenRepository).save(stored);
    }

    @Test
    void getProfile_shouldReturnUserProfile() {
        User user = new User();
        user.setId(1L);
        user.setFullName("John Doe");
        user.setEmail("john@example.com");
        user.setCreatedAt(Instant.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserProfileResponse profile = userService.getProfile(1L);

        assertEquals(1L, profile.id());
        assertEquals("John Doe", profile.fullName());
        assertEquals("john@example.com", profile.email());
    }
}