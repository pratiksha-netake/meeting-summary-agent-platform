package com.meetingsummary.meeting_summary_agent.dto;

import java.time.Instant;

public record ActionItemResponse(
        Long id,
        Long meetingId,
        String meetingTitle,
        String task,
        String assignedTo,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}