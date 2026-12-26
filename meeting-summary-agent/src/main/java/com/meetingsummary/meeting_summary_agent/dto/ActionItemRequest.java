package com.meetingsummary.meeting_summary_agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ActionItemRequest(
        @NotNull(message = "Meeting id is required")
        @Positive(message = "Meeting id must be positive")
        Long meetingId,

        @NotBlank(message = "Task is required")
        @Size(max = 2000, message = "Task cannot exceed 2000 characters")
        String task,

        @NotBlank(message = "Assigned member name is required")
        @Size(max = 200, message = "Member name cannot exceed 200 characters")
        String assignedTo
) {
}