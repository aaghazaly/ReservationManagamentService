package com.abdo.reservation_service.controller;


import com.abdo.reservation_service.dto.ExternalDTO;
import com.abdo.reservation_service.dto.ReservationDTO;
import com.abdo.reservation_service.entity.Reservation;
import com.abdo.reservation_service.service.ExternalApiService;
import com.abdo.reservation_service.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@Slf4j
public class ReservationController {

    private final ReservationService reservationService;
    private final ExternalApiService externalApiService;

    /**
     * Create a new reservation
     */
    // tested
    @PostMapping
    public CompletableFuture<ResponseEntity<ReservationDTO.Response>> createReservation(
            @Valid @RequestBody ReservationDTO.CreateRequest request,
            @RequestHeader("X-Username") String username,
            @RequestHeader("X-User-Role") String userRole) {

        log.info("Received reservation request from user: {} with role: {}", username, userRole);

        return reservationService.createReservation(request, username, userRole)
                .thenApply(response -> ResponseEntity.status(HttpStatus.CREATED).body(response))
                .exceptionally(ex -> {
                    log.error("Error creating reservation", ex);
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                });
    }

    /**
     * Get reservation by ID
     */
    // tested
    @GetMapping("/{id}")
    public ResponseEntity<ReservationDTO.Response> getReservation(@PathVariable Long id) {
        log.info("Fetching reservation with ID: {}", id);
        ReservationDTO.Response response = reservationService.getReservationById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Get reservation by transaction ID
     */
    // tested
    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<ReservationDTO.Response> getReservationByTransactionId(
            @PathVariable String transactionId) {
        log.info("Fetching reservation with transaction ID: {}", transactionId);
        ReservationDTO.Response response = reservationService.getReservationByTransactionId(transactionId);
        return ResponseEntity.ok(response);
    }

    /**
     * Get reservations with keyset pagination and filters
     */
    // tested
    @GetMapping
    public ResponseEntity<List<ReservationDTO.Response>> getReservations(
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long lastId,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String eventId,
            @RequestParam(required = false) String status) {

        log.info("Fetching reservations with pageSize: {}, lastId: {}, username: {}, eventId: {}, status: {}",
                pageSize, lastId, username, eventId, status);

        ReservationDTO.PageRequest pageRequest = ReservationDTO.PageRequest.builder()
                .pageSize(pageSize)
                .lastId(lastId)
                .username(username)
                .eventId(eventId)
                .status(status != null ? Reservation.ReservationStatus.valueOf(status) : null)
                .build();

        List<ReservationDTO.Response> reservations = reservationService.getReservations(pageRequest);
        return ResponseEntity.ok(reservations);
    }

    /**
     * Cancel reservation
     */
    // tested
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ReservationDTO.Response> cancelReservation(
            @PathVariable Long id,
            @RequestHeader("X-Username") String username) {

        log.info("Cancelling reservation {} by user: {}", id, username);
        ReservationDTO.Response response = reservationService.cancelReservation(id, username);
        return ResponseEntity.ok(response);
    }

    /**
     * Get available events (proxy to external API)
     */
//    tested
    @GetMapping("/events")
    public ResponseEntity<List<ExternalDTO.Event>> getEvents(
            ) {


        List<ExternalDTO.Event> events = externalApiService.getEvents();
        return ResponseEntity.ok(events);
    }

    /**
     * Get available chairs for an event (proxy to external API)
     */
    // tested
    @GetMapping("/events/{eventId}/chairs/available")
    public ResponseEntity<List<ExternalDTO.Chair>> getAvailableChairs(
            @PathVariable String eventId) {

        log.info("Fetching available chairs for event: {}", eventId);
        List<ExternalDTO.Chair> chairs = externalApiService.getAvailableChairs(eventId);
        return ResponseEntity.ok(chairs);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Reservation Service is running");
    }
}