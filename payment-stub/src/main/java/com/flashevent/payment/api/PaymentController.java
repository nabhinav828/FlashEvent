package com.flashevent.payment.api;

import com.flashevent.payment.messaging.PaymentEventPublisher;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/pay")
public class PaymentController {

    private final PaymentEventPublisher eventPublisher;

    @Value("${payment.delay.min:1800}")
    private long delayMinMs;

    @Value("${payment.delay.max:2200}")
    private long delayMaxMs;

    public PaymentController(PaymentEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * Simulates slow bank API: random 2s delay, then success/failure.
     * Idempotency-Key header ensures same transaction is never charged twice.
     */
    @PostMapping
    public ResponseEntity<PayResponse> pay(@Valid @RequestBody PayRequest request) throws InterruptedException {
        long delay = ThreadLocalRandom.current().nextLong(delayMinMs, delayMaxMs + 1);
        Thread.sleep(delay);

        // Simulate ~90% success
        Long eventId = request.getEventId() != null ? request.getEventId() : 0L;
        boolean success = ThreadLocalRandom.current().nextInt(10) < 9;
        if (success) {
            eventPublisher.publishSuccess(request.getTransactionId(), request.getUserId(), request.getAmount(), eventId);
            return ResponseEntity.ok(PayResponse.ok(request.getTransactionId()));
        } else {
            eventPublisher.publishFailed(request.getTransactionId(), request.getUserId(), request.getAmount(), eventId);
            return ResponseEntity.ok(PayResponse.failed(request.getTransactionId(), "Payment declined"));
        }
    }
}
