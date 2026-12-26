package com.meetingsummary.meeting_summary_agent.controller;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.meetingsummary.meeting_summary_agent.dto.SummaryResponse;
import com.meetingsummary.meeting_summary_agent.service.MeetingSummaryService;

@RestController
@RequestMapping("/api/summaries")
@Tag(name = "Summaries", description = "Async Kafka AI summary generation, status polling, history, and PDF export")
public class MeetingSummaryController {

    private final MeetingSummaryService meetingSummaryService;

    public MeetingSummaryController(MeetingSummaryService meetingSummaryService) {
        this.meetingSummaryService = meetingSummaryService;
    }

    @Operation(summary = "Queue async AI summary generation via Kafka (returns 202 Accepted)")
    @PostMapping("/generate/{meetingId}")
    public ResponseEntity<SummaryResponse> generateSummary(@PathVariable Long meetingId) {
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(meetingSummaryService.requestSummaryGeneration(meetingId));
    }

    @Operation(summary = "Get summary status and content for a meeting")
    @GetMapping("/meeting/{meetingId}")
    public ResponseEntity<SummaryResponse> getByMeetingId(@PathVariable Long meetingId) {
        return ResponseEntity.ok(meetingSummaryService.getSummaryByMeetingId(meetingId));
    }

    @Operation(summary = "List all generated summaries for the logged-in user")
    @GetMapping("/history")
    public ResponseEntity<List<SummaryResponse>> getHistory() {
        return ResponseEntity.ok(meetingSummaryService.getSummaryHistory());
    }

    @Operation(summary = "Download completed summary as PDF")
    @GetMapping("/download/{summaryId}")
    public ResponseEntity<byte[]> downloadSummaryPdf(@PathVariable Long summaryId) {
        byte[] pdf = meetingSummaryService.downloadSummaryPdf(summaryId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("meeting-summary-" + summaryId + ".pdf")
                        .build()
        );
        headers.setContentLength(pdf.length);

        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }
}