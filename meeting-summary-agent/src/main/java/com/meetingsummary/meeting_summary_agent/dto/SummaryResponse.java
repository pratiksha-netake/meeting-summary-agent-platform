package com.meetingsummary.meeting_summary_agent.dto;

import java.time.Instant;

public record SummaryResponse(
        Long id,
        Long meetingId,
        String meetingTitle,
        String status,
        String summary,
        String discussionPoints,
        String decisions,
        String actionItems,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {
}