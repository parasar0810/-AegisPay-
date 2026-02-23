package com.example.payment.service;

import com.example.payment.model.PaymentStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class MockBankService {

    /**
     * "Hot-Rod" Mock Bank Service
     * Now configured for 100% SUCCESS and minimal latency (50ms)
     * to demonstrate high-throughput Kafka processing.
     */
    public PaymentStatus processPayment(Long userId, BigDecimal amount) {
        log.info("Mock Bank: Processing SUCCESS for User: {} Amount: {}", userId, amount);

        try {
            // Minimal latency for high-speed demonstration
            TimeUnit.MILLISECONDS.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentStatus.FAILED;
        }

        return PaymentStatus.SUCCESS;
    }
}
