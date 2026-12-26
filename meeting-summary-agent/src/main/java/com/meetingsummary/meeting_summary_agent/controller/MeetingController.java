package com.meetingsummary.meeting_summary_agent.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.meetingsummary.meeting_summary_agent.dto.MeetingDetailResponse;
import com.meetingsummary.meeting_summary_agent.dto.MeetingRequest;
import com.meetingsummary.meeting_summary_agent.dto.MeetingResponse;
import com.meetingsummary.meeting_summary_agent.service.MeetingService;

@RestController
@RequestMapping("/api/meetings")
@Tag(name = "Meetings", description = "Create, upload, search, view, delete, and export meetings")
public class MeetingController {

    private final MeetingService meetingService;

    public MeetingController(MeetingService meetingService) {
        this.meetingService = meetingService;
    }

    @Operation(summary = "Create manual meeting notes")
    @PostMapping
    public ResponseEntity<MeetingResponse> create(@Valid @RequestBody MeetingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(meetingService.saveMeeting(request));
    }

    @Operation(summary = "Upload a meeting transcript file (TXT, PDF, or DOCX)")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MeetingDetailResponse> uploadTranscript(
            @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(meetingService.uploadTranscript(file));
    }

    @Operation(summary = "List or search user's meetings")
    @GetMapping
    public ResponseEntity<List<MeetingResponse>> list(
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(meetingService.getMeetings(keyword));
    }

    @Operation(summary = "Get meeting details by ID")
    @GetMapping("/{id}")
    public ResponseEntity<MeetingDetailResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(meetingService.getMeetingDetail(id));
    }

    @Operation(summary = "Delete a meeting and its summary/action items")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        meetingService.deleteMeeting(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Download full meeting report as PDF")
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        byte[] pdf = meetingService.generatePdf(id);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("meeting-report-" + id + ".pdf")
                        .build()
        );
        headers.setContentLength(pdf.length);

        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }
}