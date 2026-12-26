package meeting_ai_service.meeting_ai_service.event;

import java.time.Instant;

public record SummaryFailedEvent(
        String eventId,
        Long summaryId,
        Long meetingId,
        Long userId,
        String errorMessage,
        Instant failedAt
) {
}