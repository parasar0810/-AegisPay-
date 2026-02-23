package com.example.payment.controller;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.model.PaymentStatus;
import com.example.payment.service.MockBankService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bank")
@RequiredArgsConstructor
@Slf4j
public class MockBankController {

    private final MockBankService mockBankService;

    @PostMapping("/debit")
    public ResponseEntity<PaymentStatus> debit(@RequestBody PaymentRequest request) {
        log.info("Internal mock bank received debit request for user: {}", request.getUserId());
        PaymentStatus status = mockBankService.processPayment(request.getUserId(), request.getAmount());
        return ResponseEntity.ok(status);
    }
}
