package com.meetingsummary.meeting_summary_agent.event;

import java.time.Instant;

public record SummaryRequestedEvent(
        String eventId,
        Long summaryId,
        Long meetingId,
        Long userId,
        String meetingText,
        Instant requestedAt
) {
}