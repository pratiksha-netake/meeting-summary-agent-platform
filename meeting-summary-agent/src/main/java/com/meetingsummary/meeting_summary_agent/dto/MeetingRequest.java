package com.meetingsummary.meeting_summary_agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MeetingRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title cannot exceed 200 characters")
        String title,

        @NotBlank(message = "Meeting content is required")
        @Size(max = 1000000, message = "Meeting content is too large")
        String content
) {
}