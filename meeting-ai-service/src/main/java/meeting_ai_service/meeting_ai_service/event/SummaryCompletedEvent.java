package meeting_ai_service.meeting_ai_service.event;

import java.time.Instant;

public record SummaryCompletedEvent(
        String eventId,
        Long summaryId,
        Long meetingId,
        Long userId,
        String summary,
        String discussionPoints,
        String decisions,
        String actionItems,
        Instant completedAt
) {
}