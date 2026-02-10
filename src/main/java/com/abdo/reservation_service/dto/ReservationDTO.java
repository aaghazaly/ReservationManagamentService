package com.abdo.reservation_service.dto;


import com.abdo.reservation_service.entity.Reservation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;


// one class for all Reservation operations.

public class ReservationDTO {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest implements Serializable {
        @NotBlank(message = "Event ID is required")
        private String eventId;

        @NotBlank(message = "Chair ID is required")
        private String chairId;

        @NotNull(message = "Category type is required")
        private Reservation.CategoryType categoryType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response implements Serializable {
        private Long id;
        private String eventId;
        private String venueId;
        private String chairId;
        private String chairNumber;
        private Reservation.CategoryType categoryType;
        private String username;
        private String userRole;
        private String amount;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;
        private String transactionId;
        private Reservation.ReservationStatus status;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaymentRequest implements Serializable {
        private String transactionId;
        private String username;
        private String amount;
        private Reservation.CategoryType categoryType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaymentResponse implements Serializable {
        private String status;
        private String transactionId;
        private String message;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReservationEvent implements Serializable {
        private Long reservationId;
        private String eventId;
        private String chairId;
        private String username;
        private Reservation.CategoryType categoryType;
        private String amount;
        private String transactionId;
        private LocalDateTime reservedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PageRequest implements Serializable {
        private Integer pageSize = 20;
        private Long lastId;
        private String username;
        private String eventId;
        private Reservation.ReservationStatus status;
    }
}