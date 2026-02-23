package com.example.payment.controller;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestHeader(value = "Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentRequest request) {
        
        log.info("Received payment request with key: {}", idempotencyKey);
        PaymentResponse response = paymentService.processPayment(idempotencyKey, request);
        
        // If it was an existing successful payment, we return 200 OK.
        // If it was a new creation, we return 201 Created.
        // For simplicity, let's return 200 OK for idempotent responses and 201 for new ones?
        // Actually, distinguishing is hard without extra flags in response.
        // Standard practice: 200 or 201 is fine. Let's return 200 to be safe for both.
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @GetMapping("/idempotency/{key}")
    public ResponseEntity<PaymentResponse> getPaymentByKey(@PathVariable String key) {
        return ResponseEntity.ok(paymentService.getPaymentByKey(key));
    }

    @GetMapping
    public ResponseEntity<java.util.List<PaymentResponse>> getAllPayments() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }
}
