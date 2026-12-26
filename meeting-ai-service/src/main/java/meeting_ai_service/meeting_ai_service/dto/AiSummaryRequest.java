package meeting_ai_service.meeting_ai_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiSummaryRequest(
        @Schema(
                description = "Meeting transcript to be analyzed by the AI",
                example = "The team discussed the project release. John will complete testing by Friday."
        )
        @NotBlank(message = "Meeting text cannot be empty")
        @Size(max = 1000000, message = "Meeting text cannot exceed 1,000,000 characters")
        String meetingText
) {
}