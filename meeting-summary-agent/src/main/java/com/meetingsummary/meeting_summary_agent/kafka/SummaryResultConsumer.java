package com.meetingsummary.meeting_summary_agent.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.meetingsummary.meeting_summary_agent.dao.MeetingSummaryRepository;
import com.meetingsummary.meeting_summary_agent.event.SummaryCompletedEvent;
import com.meetingsummary.meeting_summary_agent.event.SummaryFailedEvent;
import com.meetingsummary.meeting_summary_agent.model.MeetingSummary;
import com.meetingsummary.meeting_summary_agent.model.SummaryStatus;

@Component
public class SummaryResultConsumer {

    private static final Logger log = LoggerFactory.getLogger(SummaryResultConsumer.class);
    private static final String NOT_MENTIONED = "Not mentioned";

    private final MeetingSummaryRepository meetingSummaryRepository;

    public SummaryResultConsumer(MeetingSummaryRepository meetingSummaryRepository) {
        this.meetingSummaryRepository = meetingSummaryRepository;
    }

    @Transactional
    @KafkaListener(
            topics = "${app.kafka.topics.summary-completed}",
            groupId = "${spring.kafka.consumer.group-id}",
            properties = "spring.json.value.default.type=com.meetingsummary.meeting_summary_agent.event.SummaryCompletedEvent"
    )
    public void handleSummaryCompleted(SummaryCompletedEvent event) {
        log.info("Consumed SummaryCompletedEvent: eventId={}, summaryId={}, meetingId={}",
                event.eventId(), event.summaryId(), event.meetingId());

        MeetingSummary summary = meetingSummaryRepository.findById(event.summaryId()).orElse(null);
        if (summary == null) {
            log.warn("Ignoring SummaryCompletedEvent for missing summaryId={}", event.summaryId());
            return;
        }

        // Ignore stale events from an older regeneration request
        if (summary.getEventId() != null && !summary.getEventId().equals(event.eventId())) {
            log.info("Ignoring stale SummaryCompletedEvent: eventId={}, currentEventId={}",
                    event.eventId(), summary.getEventId());
            return;
        }

        // Idempotency: ignore duplicate delivery if already completed
        if (summary.getStatus() == SummaryStatus.COMPLETED) {
            log.info("Duplicate SummaryCompletedEvent ignored: eventId={}, summaryId={}",
                    event.eventId(), event.summaryId());
            return;
        }

        summary.setStatus(SummaryStatus.COMPLETED);
        summary.setSummary(normalize(event.summary()));
        summary.setDiscussionPoints(normalize(event.discussionPoints()));
        summary.setDecisions(normalize(event.decisions()));
        summary.setActionItems(normalize(event.actionItems()));
        summary.setErrorMessage(null);

        meetingSummaryRepository.save(summary);
        log.info("Meeting summary marked COMPLETED: summaryId={}, meetingId={}",
                summary.getId(), event.meetingId());
    }

    @Transactional
    @KafkaListener(
            topics = "${app.kafka.topics.summary-failed}",
            groupId = "${spring.kafka.consumer.group-id}",
            properties = "spring.json.value.default.type=com.meetingsummary.meeting_summary_agent.event.SummaryFailedEvent"
    )
    public void handleSummaryFailed(SummaryFailedEvent event) {
        log.warn("Consumed SummaryFailedEvent: eventId={}, summaryId={}, meetingId={}",
                event.eventId(), event.summaryId(), event.meetingId());

        MeetingSummary summary = meetingSummaryRepository.findById(event.summaryId()).orElse(null);
        if (summary == null) {
            return;
        }

        if (summary.getEventId() != null && !summary.getEventId().equals(event.eventId())) {
            return;
        }

        if (summary.getStatus() == SummaryStatus.COMPLETED) {
            return;
        }

        String error = StringUtils.hasText(event.errorMessage())
                ? event.errorMessage().trim()
                : "AI summary generation failed. Please try again.";
        if (error.length() > 500) {
            error = error.substring(0, 500);
        }

        summary.setStatus(SummaryStatus.FAILED);
        summary.setErrorMessage(error);
        meetingSummaryRepository.save(summary);
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : NOT_MENTIONED;
    }
}