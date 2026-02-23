package com.example.payment.job;

import com.example.payment.model.Payment;
import com.example.payment.model.PaymentStatus;
import com.example.payment.repository.PaymentRepository;
import com.example.payment.service.MockBankService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentReconciliationJob {

    private final PaymentRepository paymentRepository;
    private final MockBankService mockBankService;

    // Run every minute
    @Scheduled(fixedDelay = 60000)
    public void reconcilePendingPayments() {
        log.info("Starting reconciliation job...");

        // Find payments stuck in PENDING for more than 2 minutes
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(2);
        List<Payment> stuckPayments = paymentRepository.findStuckPayments(PaymentStatus.PENDING, cutoffTime);

        log.info("Found {} stuck payments.", stuckPayments.size());

        for (Payment payment : stuckPayments) {
            try {
                log.info("Reconciling payment ID: {}", payment.getId());
                
                // Simulate checking status with the bank
                // In a real system, we'd call a specific status check API.
                // Here, we re-invoke the process logic or just assume success/failure randomly again.
                // Let's assume re-processing is safe or we use a dedicated check method.
                // We'll reuse the mock bank process method to get a final status.
                PaymentStatus newStatus = mockBankService.processPayment(payment.getUserId(), payment.getAmount());
                
                payment.setStatus(newStatus);
                payment.setUpdatedAt(LocalDateTime.now());
                paymentRepository.save(payment);
                
                log.info("Payment ID: {} reconciled to status: {}", payment.getId(), newStatus);
            } catch (Exception e) {
                log.error("Failed to reconcile payment ID: {}", payment.getId(), e);
            }
        }
        
        log.info("Reconciliation job completed.");
    }
}
