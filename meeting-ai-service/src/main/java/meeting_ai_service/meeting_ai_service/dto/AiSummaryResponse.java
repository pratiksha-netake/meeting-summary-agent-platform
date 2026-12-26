package meeting_ai_service.meeting_ai_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AiSummaryResponse(
        @Schema(description = "Professional concise meeting summary")
        String summary,

        @Schema(description = "Key discussion points as a numbered list")
        String discussionPoints,

        @Schema(description = "Decisions made during the meeting as a numbered list")
        String decisions,

        @Schema(description = "Action items with owner and deadline when mentioned")
        String actionItems
) {
}