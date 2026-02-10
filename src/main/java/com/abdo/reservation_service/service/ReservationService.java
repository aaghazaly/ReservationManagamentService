package com.abdo.reservation_service.service;


import com.abdo.reservation_service.dto.*;
import com.abdo.reservation_service.entity.Reservation;
import com.abdo.reservation_service.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ExternalApiService externalApiService;
    private final PaymentService paymentService;
    private final KafkaProducerService kafkaProducerService;

    /**
     * Create reservation with payment processing
     * 1. Set chair status to PENDING
     * 2. Process payment (5 seconds delay)
     * 3. If payment succeeds within 8 seconds, set chair to RESERVED
     * 4. If payment times out or fails, set chair back to AVAILABLE
     * 5. Send to Kafka only on success
     */
    @Transactional
    public CompletableFuture<ReservationDTO.Response> createReservation(
            ReservationDTO.CreateRequest request,
            String username,
            String userRole) {

        log.info("Creating reservation for user: {}, event: {}, chair: {}",
                username, request.getEventId(), request.getChairId());

        // Validate chair is available
        ExternalDTO.Chair chair = externalApiService.getChairDetails(request.getChairId());
        if (chair == null) {
            throw new RuntimeException("Chair not found: " + request.getChairId());
        }

        if (!"AVAILABLE".equalsIgnoreCase(chair.getStatus())) {
            throw new RuntimeException("Chair is not available: " + request.getChairId());
        }

        // Check if chair already reserved
        List<Reservation.ReservationStatus> activeStatuses = List.of(
                Reservation.ReservationStatus.PENDING,
                Reservation.ReservationStatus.RESERVED
        );

        reservationRepository.findByChairIdAndEventIdAndStatusIn(
                request.getChairId(),
                request.getEventId(),
                activeStatuses
        ).ifPresent(r -> {
            throw new RuntimeException("Chair already has an active reservation");
        });

        // Get category price
        ExternalDTO.CategoryPrice categoryPrice = externalApiService.getCategoryPrice(request.getCategoryType());
        String amount = String.valueOf(categoryPrice.getPrice());

        // Generate transaction ID
        String transactionId = paymentService.generateTransactionId();

        // Create reservation with PENDING status
        Reservation reservation = Reservation.builder()
                .eventId(request.getEventId())
                .venueId(chair.getVenueId())
                .chairId(request.getChairId())
                .chairNumber(chair.getChairNumber())
                .categoryType(request.getCategoryType())
                .username(username)
                .userRole(userRole)
                .amount(amount)
                .transactionId(transactionId)
                .status(Reservation.ReservationStatus.PENDING)
                .build();

        reservation = reservationRepository.save(reservation);
        log.info("Reservation created with ID: {} and status PENDING", reservation.getId());

        // Update chair status to PENDING
        boolean chairUpdated = externalApiService.updateChairStatus(
                request.getChairId(),
                "PENDING",
                username,
                userRole
        );

        if (!chairUpdated) {
            log.error("Failed to update chair status to PENDING for chair: {}", request.getChairId());
            reservation.setStatus(Reservation.ReservationStatus.FAILED);
            reservationRepository.save(reservation);
            throw new RuntimeException("Failed to update chair status");
        }

        Long reservationId = reservation.getId();

        // Process payment asynchronously with 8-second timeout
        ReservationDTO.PaymentRequest paymentRequest = ReservationDTO.PaymentRequest.builder()
                .transactionId(transactionId)
                .username(username)
                .amount(amount)
                .categoryType(request.getCategoryType())
                .build();

        return processPaymentWithTimeout(reservationId, paymentRequest, request.getChairId(), username, userRole);
    }

    private CompletableFuture<ReservationDTO.Response> processPaymentWithTimeout(
            Long reservationId,
            ReservationDTO.PaymentRequest paymentRequest,
            String chairId,
            String username,
            String userRole) {

        CompletableFuture<ReservationDTO.PaymentResponse> paymentFuture =
                paymentService.processPayment(paymentRequest);

        return paymentFuture
                .orTimeout(8, TimeUnit.SECONDS)
                .handle((paymentResponse, throwable) -> {
                    Reservation reservation = reservationRepository.findById(reservationId)
                            .orElseThrow(() -> new RuntimeException("Reservation not found"));

                    if (throwable != null) {
                        if (throwable instanceof TimeoutException) {
                            log.error("Payment timed out for transaction: {}", paymentRequest.getTransactionId());
                            handlePaymentFailure(reservation, chairId, username, userRole, "Payment timeout");
                        } else {
                            log.error("Payment failed for transaction: {}", paymentRequest.getTransactionId(), throwable);
                            handlePaymentFailure(reservation, chairId, username, userRole, "Payment failed");
                        }
                        return convertToResponse(reservation);
                    }

                    if ("PAID".equalsIgnoreCase(paymentResponse.getStatus())) {
                        log.info("Payment successful for transaction: {}", paymentRequest.getTransactionId());
                        handlePaymentSuccess(reservation, chairId, username, userRole);
                    } else {
                        log.error("Payment failed with status: {} for transaction: {}",
                                paymentResponse.getStatus(), paymentRequest.getTransactionId());
                        handlePaymentFailure(reservation, chairId, username, userRole, "Payment declined");
                    }

                    return convertToResponse(reservation);
                });
    }

    @Transactional
    protected void handlePaymentSuccess(Reservation reservation, String chairId, String username, String userRole) {
        // Update reservation status to RESERVED
        reservation.setStatus(Reservation.ReservationStatus.RESERVED);
        reservation.setCompletedAt(LocalDateTime.now());
        reservationRepository.save(reservation);

        log.info("Reservation {} completed successfully", reservation.getId());

        // Update chair status to RESERVED
        boolean chairUpdated = externalApiService.updateChairStatus(chairId, "RESERVED", username, userRole);

        if (!chairUpdated) {
            log.error("Failed to update chair status to RESERVED for chair: {}", chairId);
        }

        // Evict cache for chairs
        evictChairsCache(reservation.getEventId());

        // Send to Kafka only on success
        ReservationDTO.ReservationEvent event = ReservationDTO.ReservationEvent.builder()
                .reservationId(reservation.getId())
                .eventId(reservation.getEventId())
                .chairId(reservation.getChairId())
                .username(reservation.getUsername())
                .categoryType(reservation.getCategoryType())
                .amount(reservation.getAmount())
                .transactionId(reservation.getTransactionId())
                .reservedAt(reservation.getCompletedAt())
                .build();

        kafkaProducerService.sendReservationEvent(event);
        log.info("Reservation event sent to Kafka for reservation: {}", reservation.getId());
    }

    @Transactional
    protected void handlePaymentFailure(Reservation reservation, String chairId, String username, String userRole, String reason) {
        // Update reservation status to FAILED
        reservation.setStatus(Reservation.ReservationStatus.FAILED);
        reservationRepository.save(reservation);

        log.info("Reservation {} marked as FAILED: {}", reservation.getId(), reason);

        // Update chair status back to AVAILABLE
        boolean chairUpdated = externalApiService.updateChairStatus(chairId, "AVAILABLE", username, userRole);

        if (!chairUpdated) {
            log.error("Failed to update chair status to AVAILABLE for chair: {}", chairId);
        }

        // Evict cache for chairs
        evictChairsCache(reservation.getEventId());
    }

    @CacheEvict(value = "chairs", key = "#eventId")
    public void evictChairsCache(String eventId) {
        log.debug("Evicted chairs cache for event: {}", eventId);
    }

    @Cacheable(value = "reservations", key = "#id")
    public ReservationDTO.Response getReservationById(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        return convertToResponse(reservation);
    }

    public ReservationDTO.Response getReservationByTransactionId(String transactionId) {
        Reservation reservation = reservationRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Reservation not found with transaction ID: " + transactionId));

        return convertToResponse(reservation);
    }

    /**
     * Get reservations with keyset pagination
     */
    public List<ReservationDTO.Response> getReservations(ReservationDTO.PageRequest pageRequest) {
        int pageSize = Math.min(
                pageRequest.getPageSize() != null ? pageRequest.getPageSize() : 20,
                100
        );

        Pageable pageable = PageRequest.of(0, pageSize);
        List<Reservation> reservations;

        if (pageRequest.getLastId() != null) {
            // Continue from lastId
            reservations = reservationRepository.findWithFilters(
                    pageRequest.getLastId(),
                    pageRequest.getUsername(),
                    pageRequest.getEventId(),
                    pageRequest.getStatus(),
                    pageable
            );
        } else {
            // First page
            reservations = reservationRepository.findFirstPageWithFilters(
                    pageRequest.getUsername(),
                    pageRequest.getEventId(),
                    pageRequest.getStatus(),
                    pageable
            );
        }

        return reservations.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReservationDTO.Response cancelReservation(Long id, String username) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        if (!reservation.getUsername().equals(username)) {
            throw new RuntimeException("You can only cancel your own reservations");
        }

        if (reservation.getStatus() == Reservation.ReservationStatus.CANCELLED) {
            throw new RuntimeException("Reservation is already cancelled");
        }

        if (reservation.getStatus() == Reservation.ReservationStatus.FAILED) {
            throw new RuntimeException("Cannot cancel a failed reservation");
        }

        reservation.setStatus(Reservation.ReservationStatus.CANCELLED);
        reservation = reservationRepository.save(reservation);

        // Update chair status to AVAILABLE
        externalApiService.updateChairStatus(
                reservation.getChairId(),
                "AVAILABLE",
                username,
                reservation.getUserRole()
        );

        // Evict cache
        evictChairsCache(reservation.getEventId());

        log.info("Reservation {} cancelled by user {}", id, username);

        return convertToResponse(reservation);
    }

    private ReservationDTO.Response convertToResponse(Reservation reservation) {
        return ReservationDTO.Response.builder()
                .id(reservation.getId())
                .eventId(reservation.getEventId())
                .venueId(reservation.getVenueId())
                .chairId(reservation.getChairId())
                .chairNumber(reservation.getChairNumber())
                .categoryType(reservation.getCategoryType())
                .username(reservation.getUsername())
                .userRole(reservation.getUserRole())
                .amount(reservation.getAmount())
                .createdAt(reservation.getCreatedAt())
                .completedAt(reservation.getCompletedAt())
                .transactionId(reservation.getTransactionId())
                .status(reservation.getStatus())
                .build();
    }
}