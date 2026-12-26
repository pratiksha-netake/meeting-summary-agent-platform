package com.meetingsummary.meeting_summary_agent.dto;

import java.time.Instant;

public record MeetingDetailResponse(
        Long id,
        String title,
        String content,
        String type,
        String fileName,
        String fileType,
        Instant createdAt
) {
}