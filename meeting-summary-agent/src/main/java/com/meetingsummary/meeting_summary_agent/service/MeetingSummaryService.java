package com.meetingsummary.meeting_summary_agent.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import com.meetingsummary.meeting_summary_agent.dao.MeetingRepository;
import com.meetingsummary.meeting_summary_agent.dao.MeetingSummaryRepository;
import com.meetingsummary.meeting_summary_agent.dto.SummaryResponse;
import com.meetingsummary.meeting_summary_agent.event.SummaryRequestedEvent;
import com.meetingsummary.meeting_summary_agent.exception.ResourceNotFoundException;
import com.meetingsummary.meeting_summary_agent.kafka.SummaryEventProducer;
import com.meetingsummary.meeting_summary_agent.model.Meeting;
import com.meetingsummary.meeting_summary_agent.model.MeetingSummary;
import com.meetingsummary.meeting_summary_agent.model.SummaryStatus;
import com.meetingsummary.meeting_summary_agent.security.CurrentUserService;

@Service
public class MeetingSummaryService {

    private static final Logger log = LoggerFactory.getLogger(MeetingSummaryService.class);

    private final MeetingSummaryRepository meetingSummaryRepository;
    private final MeetingRepository meetingRepository;
    private final CurrentUserService currentUserService;
    private final SummaryEventProducer summaryEventProducer;
    private final PdfReportService pdfReportService;

    public MeetingSummaryService(
            MeetingSummaryRepository meetingSummaryRepository,
            MeetingRepository meetingRepository,
            CurrentUserService currentUserService,
            SummaryEventProducer summaryEventProducer,
            PdfReportService pdfReportService) {

        this.meetingSummaryRepository = meetingSummaryRepository;
        this.meetingRepository = meetingRepository;
        this.currentUserService = currentUserService;
        this.summaryEventProducer = summaryEventProducer;
        this.pdfReportService = pdfReportService;
    }

    @Transactional
    public SummaryResponse requestSummaryGeneration(Long meetingId) {
        if (meetingId == null || meetingId <= 0) {
            throw new IllegalArgumentException("Invalid meeting ID");
        }

        Long userId = currentUserService.getCurrentUserId();

        Meeting meeting = meetingRepository.findByIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + meetingId));

        if (!StringUtils.hasText(meeting.getContent())) {
            throw new IllegalArgumentException("Meeting notes are empty. Cannot generate summary.");
        }

        MeetingSummary meetingSummary = meetingSummaryRepository
                .findByMeeting_Id(meetingId)
                .orElseGet(MeetingSummary::new);

        // Avoid duplicate Kafka publish if a job is already in progress
        if (meetingSummary.getId() != null && meetingSummary.getStatus() == SummaryStatus.PENDING) {
            log.info("Summary generation already PENDING: meetingId={}, summaryId={}",
                    meetingId, meetingSummary.getId());
            return toResponse(meetingSummary, meeting);
        }

        String eventId = UUID.randomUUID().toString();
        meetingSummary.setMeeting(meeting);
        meetingSummary.setStatus(SummaryStatus.PENDING);
        meetingSummary.setEventId(eventId);
        meetingSummary.setErrorMessage(null);

        MeetingSummary saved = meetingSummaryRepository.save(meetingSummary);

        SummaryRequestedEvent event = new SummaryRequestedEvent(
                eventId,
                saved.getId(),
                meeting.getId(),
                userId,
                meeting.getContent(),
                Instant.now()
        );

        // Publish to Kafka ONLY after DB transaction commits cleanly
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    summaryEventProducer.publishSummaryRequested(event);
                }
            });
        } else {
            summaryEventProducer.publishSummaryRequested(event);
        }

        log.info("Queued summary generation via Kafka: meetingId={}, summaryId={}, eventId={}",
                meetingId, saved.getId(), eventId);

        return toResponse(saved, meeting);
    }

    @Transactional(readOnly = true)
    public SummaryResponse getSummaryByMeetingId(Long meetingId) {
        if (meetingId == null || meetingId <= 0) {
            throw new IllegalArgumentException("Invalid meeting ID");
        }
        Long userId = currentUserService.getCurrentUserId();

        MeetingSummary summary = meetingSummaryRepository
                .findByMeeting_IdAndMeeting_UserId(meetingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No summary found for meeting id: " + meetingId));

        return toResponse(summary, summary.getMeeting());
    }

    @Transactional(readOnly = true)
    public List<SummaryResponse> getSummaryHistory() {
        Long userId = currentUserService.getCurrentUserId();

        return meetingSummaryRepository
                .findByMeeting_UserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(s -> toResponse(s, s.getMeeting()))
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] downloadSummaryPdf(Long summaryId) {
        if (summaryId == null || summaryId <= 0) {
            throw new IllegalArgumentException("Invalid summary ID");
        }
        Long userId = currentUserService.getCurrentUserId();

        MeetingSummary summary = meetingSummaryRepository
                .findByIdAndMeeting_UserId(summaryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Summary not found with id: " + summaryId));

        if (summary.getStatus() != SummaryStatus.COMPLETED) {
            throw new IllegalStateException("Summary is not completed yet (status: " + summary.getStatus() + ")");
        }

        return pdfReportService.generateSummaryReport(summary.getMeeting(), summary);
    }

    private SummaryResponse toResponse(MeetingSummary s, Meeting m) {
        return new SummaryResponse(
                s.getId(),
                m.getId(),
                m.getTitle(),
                s.getStatus().name(),
                s.getSummary(),
                s.getDiscussionPoints(),
                s.getDecisions(),
                s.getActionItems(),
                s.getErrorMessage(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}