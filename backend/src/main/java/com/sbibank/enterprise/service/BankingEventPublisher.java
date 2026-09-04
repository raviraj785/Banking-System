package com.sbibank.enterprise.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class BankingEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(BankingEventPublisher.class);

    @Autowired(required = false)
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Async
    public void publishEvent(String topic, String key, Object payload) {
        logger.info("[BANKING EVENT] Topic: {}, Key: {}, Payload: {}", topic, key, payload);
        if (kafkaTemplate != null) {
            try {
                kafkaTemplate.send(topic, key, payload);
            } catch (Exception e) {
                logger.warn("Kafka broker unreachable, event logged locally: {}", e.getMessage());
            }
        }
    }
}
