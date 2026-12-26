package com.meetingsummary.meeting_summary_agent.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.meetingsummary.meeting_summary_agent.event.SummaryRequestedEvent;

@Component
public class SummaryEventProducer {

    private static final Logger log = LoggerFactory.getLogger(SummaryEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String summaryRequestedTopic;

    public SummaryEventProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.summary-requested}") String summaryRequestedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.summaryRequestedTopic = summaryRequestedTopic;
    }

    public void publishSummaryRequested(SummaryRequestedEvent event) {
        String key = String.valueOf(event.meetingId());

        kafkaTemplate.send(summaryRequestedTopic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish SummaryRequestedEvent: eventId={}, meetingId={}",
                                event.eventId(), event.meetingId(), ex);
                    } else if (result != null && result.getRecordMetadata() != null) {
                        log.info("Published SummaryRequestedEvent: eventId={}, meetingId={}, partition={}, offset={}",
                                event.eventId(),
                                event.meetingId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}