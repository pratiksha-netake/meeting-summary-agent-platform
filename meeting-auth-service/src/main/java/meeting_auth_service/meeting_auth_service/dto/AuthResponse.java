package meeting_auth_service.meeting_auth_service.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        Long userId,
        String fullName,
        String email
) {
}