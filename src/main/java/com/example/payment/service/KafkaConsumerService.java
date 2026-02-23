package com.example.payment.service;

import com.example.payment.dto.PaymentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final PaymentService paymentService;

    @KafkaListener(topics = "${payment.topic.name}", groupId = "payment-group", concurrency = "10")
    public void consume(PaymentEvent event) {
        log.info("CONSUMER: Received payment event for key: {}", event.getIdempotencyKey());
        try {
            paymentService.executeBankTransactionAsync(event.getIdempotencyKey());
        } catch (Exception e) {
            log.error("CONSUMER: Failed to process event for key: {}", event.getIdempotencyKey(), e);
        }
    }
}
