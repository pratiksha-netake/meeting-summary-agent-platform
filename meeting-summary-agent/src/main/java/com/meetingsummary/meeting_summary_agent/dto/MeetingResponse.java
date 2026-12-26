package com.meetingsummary.meeting_summary_agent.dto;

import java.time.Instant;

public record MeetingResponse(
        Long id,
        String title,
        String type,
        String fileName,
        String fileType,
        Instant createdAt
) {
}