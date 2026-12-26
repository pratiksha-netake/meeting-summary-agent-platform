package com.meetingsummary.meeting_summary_agent.event;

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