package com.example.payment.service;

import com.example.payment.dto.PaymentEvent;
import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.model.Payment;
import com.example.payment.model.PaymentStatus;
import com.example.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MockBankService mockBankService;
    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;

    @Value("${payment.topic.name}")
    private String paymentTopic;

    public PaymentResponse processPayment(String idempotencyKey, PaymentRequest request) {
        log.info("API: Received request for key: {}. Status: ASYNC_START", idempotencyKey);

        // 1. Idempotency Check
        Optional<Payment> existingPayment = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingPayment.isPresent()) {
            log.info("API: Key exists. Returning state: {}", existingPayment.get().getStatus());
            return mapToResponse(existingPayment.get());
        }

        // 2. Immediate DB Reservation (PENDING)
        Payment newPayment = Payment.builder()
                .idempotencyKey(idempotencyKey)
                .userId(request.getUserId())
                .amount(request.getAmount())
                .status(PaymentStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        try {
            newPayment = paymentRepository.save(newPayment);
            log.info("API: Created PENDING record #{}", newPayment.getId());
        } catch (DataIntegrityViolationException e) {
            return mapToResponse(paymentRepository.findByIdempotencyKey(idempotencyKey).get());
        }

        // 3. Publish to Kafka
        PaymentEvent event = PaymentEvent.builder()
                .idempotencyKey(idempotencyKey)
                .userId(request.getUserId())
                .amount(request.getAmount())
                .build();

        log.info("API: Publishing to Kafka Topic: {}", paymentTopic);
        kafkaTemplate.send(paymentTopic, idempotencyKey, event);

        return mapToResponse(newPayment);
    }

    // This is now called by the Kafka Consumer
    @Transactional
    public void executeBankTransactionAsync(String idempotencyKey) {
        log.info("WORKER: Received event for key: {}", idempotencyKey);
        
        Payment payment = paymentRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new RuntimeException("Payment not found for key: " + idempotencyKey));

        // Skip if already processed (Safety)
        if (payment.getStatus() != PaymentStatus.PENDING) {
            log.warn("WORKER: Payment {} already in state: {}. Skipping.", payment.getId(), payment.getStatus());
            return;
        }

        int maxRetries = 3;
        int attempt = 0;
        PaymentStatus finalStatus = PaymentStatus.FAILED;

        while (attempt < maxRetries) {
            try {
                attempt++;
                log.info("WORKER: Bank Call Attempt {}/{}", attempt, maxRetries);
                finalStatus = mockBankService.processPayment(payment.getUserId(), payment.getAmount());
                
                if (finalStatus == PaymentStatus.SUCCESS) {
                    break;
                } else if (finalStatus == PaymentStatus.FAILED) {
                    payment.setFailureReason("Scenario: Hard Decline. Rejected by bank.");
                    break;
                }
            } catch (Exception e) {
                log.error("WORKER: Error on attempt {}", attempt, e);
                if (attempt == maxRetries) {
                    finalStatus = PaymentStatus.FAILED; 
                    payment.setFailureReason("Scenario: Network Instability after 3 retries.");
                }
                try { Thread.sleep(500 * attempt); } catch (InterruptedException ie) { break; }
            }
        }

        payment.setStatus(finalStatus);
        payment.setRetryCount(attempt);
        payment.setUpdatedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        log.info("WORKER: Final state for payment {}: {}", payment.getId(), finalStatus);
    }

    public java.util.List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    public PaymentResponse getPaymentById(Long id) {
        return paymentRepository.findById(id).map(this::mapToResponse).orElseThrow();
    }

    public PaymentResponse getPaymentByKey(String key) {
        return paymentRepository.findByIdempotencyKey(key).map(this::mapToResponse).orElseThrow();
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .idempotencyKey(payment.getIdempotencyKey())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
