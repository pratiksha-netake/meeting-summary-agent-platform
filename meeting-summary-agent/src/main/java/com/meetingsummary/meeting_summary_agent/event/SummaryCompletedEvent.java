package com.meetingsummary.meeting_summary_agent.event;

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