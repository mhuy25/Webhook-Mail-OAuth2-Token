package com.example.VpBankMailOAuth2Token.kafka.consumer;

import com.example.VpBankMailOAuth2Token.kafka.topic.KafkaTopic;
import com.example.VpBankMailOAuth2Token.mongo.mail.MailLog;
import com.example.VpBankMailOAuth2Token.mongo.mail.MailLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventConsumer {
    private final MailLogRepository mailRepo;
    private final ObjectMapper mapper;

    @KafkaListener(topics = {KafkaTopic.RECEIVED_EMAIL,}, groupId = "${spring.kafka.consumer.group-id}")
    public void consumeAuthEvent(@Header(KafkaHeaders.RECEIVED_TOPIC) String topic , String message) {
        try {
            initAuthLogData(topic, message);
        } catch (Exception e) {
            errorMessage(topic, e.getMessage());
        }
    }

    private void initAuthLogData(String event, String message) throws JsonProcessingException {
        JsonNode json = mapper.readTree(message);
        MailLog log = new MailLog();
        log.setContent(json.get("content").asText());
        log.setTimestamp(LocalDateTime.now());
        mailRepo.save(log);
    }

    private void errorMessage(String event, String message) {
        log.info("Kafka#{} listen errors: {}", event, message);
    }
}
