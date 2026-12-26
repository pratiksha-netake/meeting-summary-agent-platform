package meeting_ai_service.meeting_ai_service.Controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import meeting_ai_service.meeting_ai_service.Service.AiService;
import meeting_ai_service.meeting_ai_service.dto.AiSummaryRequest;
import meeting_ai_service.meeting_ai_service.dto.AiSummaryResponse;
import meeting_ai_service.meeting_ai_service.exception.UnauthorizedInternalRequestException;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Summary (Internal)", description = "Internal endpoint for testing Gemini summarization")
public class AiController {

    private final AiService aiService;
    private final byte[] expectedApiKey;

    public AiController(
            AiService aiService,
            @Value("${app.internal.api-key}") String internalApiKey) {

        if (internalApiKey == null || internalApiKey.isBlank()) {
            throw new IllegalArgumentException("Internal API key must be configured");
        }
        this.aiService = aiService;
        this.expectedApiKey = internalApiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Operation(summary = "Generate meeting summary (internal use only — requires X-Internal-Api-Key)")
    @PostMapping(
            value = "/summary",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AiSummaryResponse> generateSummary(
            @RequestHeader(value = "X-Internal-Api-Key", required = false) String apiKey,
            @Valid @RequestBody AiSummaryRequest request) {

        if (apiKey == null || !MessageDigest.isEqual(
                expectedApiKey,
                apiKey.getBytes(StandardCharsets.UTF_8))) {
            throw new UnauthorizedInternalRequestException("Invalid or missing internal API key");
        }

        return ResponseEntity.ok(aiService.generateSummary(request));
    }
}