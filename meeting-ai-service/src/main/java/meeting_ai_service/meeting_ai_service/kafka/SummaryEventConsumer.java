package meeting_ai_service.meeting_ai_service.kafka;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import meeting_ai_service.meeting_ai_service.Service.AiService;
import meeting_ai_service.meeting_ai_service.dto.AiSummaryRequest;
import meeting_ai_service.meeting_ai_service.dto.AiSummaryResponse;
import meeting_ai_service.meeting_ai_service.event.SummaryCompletedEvent;
import meeting_ai_service.meeting_ai_service.event.SummaryFailedEvent;
import meeting_ai_service.meeting_ai_service.event.SummaryRequestedEvent;
import meeting_ai_service.meeting_ai_service.exception.AiServiceException;

@Component
public class SummaryEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SummaryEventConsumer.class);

    private final AiService aiService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String summaryCompletedTopic;
    private final String summaryFailedTopic;

    public SummaryEventConsumer(
            AiService aiService,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.summary-completed}") String summaryCompletedTopic,
            @Value("${app.kafka.topics.summary-failed}") String summaryFailedTopic) {

        this.aiService = aiService;
        this.kafkaTemplate = kafkaTemplate;
        this.summaryCompletedTopic = summaryCompletedTopic;
        this.summaryFailedTopic = summaryFailedTopic;
    }

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(delay = 2000L, multiplier = 2.0, maxDelay = 10000L),
            dltStrategy = DltStrategy.FAIL_ON_ERROR,
            include = {AiServiceException.class}
    )
    @KafkaListener(
            topics = "${app.kafka.topics.summary-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void handleSummaryRequested(SummaryRequestedEvent event) {
        log.info("Consumed SummaryRequestedEvent: eventId={}, meetingId={}, summaryId={}",
                event.eventId(), event.meetingId(), event.summaryId());

        AiSummaryResponse aiResponse = aiService.generateSummary(
                new AiSummaryRequest(event.meetingText())
        );

        SummaryCompletedEvent completedEvent = new SummaryCompletedEvent(
                event.eventId(),
                event.summaryId(),
                event.meetingId(),
                event.userId(),
                aiResponse.summary(),
                aiResponse.discussionPoints(),
                aiResponse.decisions(),
                aiResponse.actionItems(),
                Instant.now()
        );

        kafkaTemplate.send(
                summaryCompletedTopic,
                String.valueOf(event.meetingId()),
                completedEvent
        );

        log.info("Published SummaryCompletedEvent: eventId={}, meetingId={}",
                event.eventId(), event.meetingId());
    }

    @DltHandler
    public void handleDlt(
            SummaryRequestedEvent event,
            @Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String exceptionMessage) {

        log.error("Summary job exhausted retries and moved to DLT: eventId={}, meetingId={}, reason={}",
                event.eventId(), event.meetingId(), exceptionMessage);

        SummaryFailedEvent failedEvent = new SummaryFailedEvent(
                event.eventId(),
                event.summaryId(),
                event.meetingId(),
                event.userId(),
                "AI summary generation failed after retries. Please try again.",
                Instant.now()
        );

        kafkaTemplate.send(
                summaryFailedTopic,
                String.valueOf(event.meetingId()),
                failedEvent
        );
    }
}