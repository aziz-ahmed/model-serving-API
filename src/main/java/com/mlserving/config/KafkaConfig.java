package com.mlserving.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic inferenceRequestTopic() {
        return TopicBuilder.name("ml-inference-requests")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inferenceResponseTopic() {
        return TopicBuilder.name("ml-inference-responses")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
