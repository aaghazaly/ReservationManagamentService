package com.abdo.reservation_service.service;


import com.abdo.reservation_service.dto.ReservationDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class PaymentService {

    @Value("${external.api.payment.processing-delay:5000}")
    private long processingDelay;

    /**
     * Simulates external payment API call
     * Waits 5 seconds then returns success
     */
    public CompletableFuture<ReservationDTO.PaymentResponse> processPayment(
            ReservationDTO.PaymentRequest paymentRequest) {

        log.info("Processing payment for transaction: {}", paymentRequest.getTransactionId());

        return CompletableFuture.supplyAsync(() -> {
            try {
                // Simulate payment processing delay (5 seconds)
                log.info("Payment processing started for transaction: {}, waiting {} ms",
                        paymentRequest.getTransactionId(), processingDelay);

                TimeUnit.MILLISECONDS.sleep(processingDelay);

                // Simulate successful payment
                log.info("Payment completed successfully for transaction: {}",
                        paymentRequest.getTransactionId());

                return ReservationDTO.PaymentResponse.builder()
                        .status("PAID")
                        .transactionId(paymentRequest.getTransactionId())
                        .message("Payment processed successfully")
                        .build();

            } catch (InterruptedException e) {
                log.error("Payment processing interrupted for transaction: {}",
                        paymentRequest.getTransactionId(), e);
                Thread.currentThread().interrupt();

                return ReservationDTO.PaymentResponse.builder()
                        .status("FAILED")
                        .transactionId(paymentRequest.getTransactionId())
                        .message("Payment processing interrupted")
                        .build();
            } catch (Exception e) {
                log.error("Payment processing failed for transaction: {}",
                        paymentRequest.getTransactionId(), e);

                return ReservationDTO.PaymentResponse.builder()
                        .status("FAILED")
                        .transactionId(paymentRequest.getTransactionId())
                        .message("Payment processing failed: " + e.getMessage())
                        .build();
            }
        });
    }

    /**
     * Generate unique transaction ID
     */
    public String generateTransactionId() {
        return "TXN-" + UUID.randomUUID().toString();
    }
}