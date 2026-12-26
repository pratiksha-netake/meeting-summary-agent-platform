package meeting_ai_service.meeting_ai_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.summary-requested}")
    private String summaryRequestedTopic;

    @Value("${app.kafka.topics.summary-completed}")
    private String summaryCompletedTopic;

    @Value("${app.kafka.topics.summary-failed}")
    private String summaryFailedTopic;

    @Bean
    public NewTopic summaryRequestedTopic() {
        return TopicBuilder.name(summaryRequestedTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic summaryCompletedTopic() {
        return TopicBuilder.name(summaryCompletedTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic summaryFailedTopic() {
        return TopicBuilder.name(summaryFailedTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }
}