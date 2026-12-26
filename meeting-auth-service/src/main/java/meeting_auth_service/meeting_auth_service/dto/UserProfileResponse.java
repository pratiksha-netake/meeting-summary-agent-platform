package meeting_auth_service.meeting_auth_service.dto;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        Instant createdAt
) {
}