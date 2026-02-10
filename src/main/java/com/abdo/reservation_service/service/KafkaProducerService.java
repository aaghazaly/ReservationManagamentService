package com.abdo.reservation_service.service;


import com.abdo.reservation_service.dto.ReservationDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.reservation-events}")
    private String reservationEventsTopic;

    public void sendReservationEvent(ReservationDTO.ReservationEvent event) {
        try {
            log.info("Sending reservation event to Kafka topic {}: {}",
                    reservationEventsTopic, event.getReservationId());

            CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(
                    reservationEventsTopic,
                    event.getReservationId().toString(),
                    event
            );

            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    log.info("Successfully sent reservation event for reservation ID: {} to partition: {} with offset: {}",
                            event.getReservationId(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                } else {
                    log.error("Failed to send reservation event for reservation ID: {}",
                            event.getReservationId(), ex);
                }
            });

        } catch (Exception e) {
            log.error("Error sending reservation event to Kafka for reservation ID: {}",
                    event.getReservationId(), e);
            throw new RuntimeException("Failed to send reservation event to Kafka", e);
        }
    }
}