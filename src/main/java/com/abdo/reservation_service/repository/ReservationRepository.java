package com.abdo.reservation_service.repository;

import com.abdo.reservation_service.entity.Reservation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByTransactionId(String transactionId);

    Optional<Reservation> findByChairIdAndEventIdAndStatusIn(
            String chairId,
            String eventId,
            List<Reservation.ReservationStatus> statuses
    );

    // Keyset pagination - find reservations with ID greater than lastId
    @Query("SELECT r FROM Reservation r WHERE r.id > :lastId ORDER BY r.id ASC")
    List<Reservation> findByIdGreaterThanOrderByIdAsc(
            @Param("lastId") Long lastId,
            Pageable pageable
    );

    // Keyset pagination with username filter
    @Query("SELECT r FROM Reservation r WHERE r.id > :lastId AND r.username = :username ORDER BY r.id ASC")
    List<Reservation> findByIdGreaterThanAndUsernameOrderByIdAsc(
            @Param("lastId") Long lastId,
            @Param("username") String username,
            Pageable pageable
    );

    // Keyset pagination with eventId filter
    @Query("SELECT r FROM Reservation r WHERE r.id > :lastId AND r.eventId = :eventId ORDER BY r.id ASC")
    List<Reservation> findByIdGreaterThanAndEventIdOrderByIdAsc(
            @Param("lastId") Long lastId,
            @Param("eventId") String eventId,
            Pageable pageable
    );

    // Keyset pagination with status filter
    @Query("SELECT r FROM Reservation r WHERE r.id > :lastId AND r.status = :status ORDER BY r.id ASC")
    List<Reservation> findByIdGreaterThanAndStatusOrderByIdAsc(
            @Param("lastId") Long lastId,
            @Param("status") Reservation.ReservationStatus status,
            Pageable pageable
    );

    // Keyset pagination with multiple filters
    @Query("SELECT r FROM Reservation r WHERE r.id > :lastId " +
            "AND (:username IS NULL OR r.username = :username) " +
            "AND (:eventId IS NULL OR r.eventId = :eventId) " +
            "AND (:status IS NULL OR r.status = :status) " +
            "ORDER BY r.id ASC")
    List<Reservation> findWithFilters(
            @Param("lastId") Long lastId,
            @Param("username") String username,
            @Param("eventId") String eventId,
            @Param("status") Reservation.ReservationStatus status,
            Pageable pageable
    );

    // First page without lastId
    @Query("SELECT r FROM Reservation r ORDER BY r.id ASC")
    List<Reservation> findFirstPage(Pageable pageable);

    // First page with username filter
    @Query("SELECT r FROM Reservation r WHERE r.username = :username ORDER BY r.id ASC")
    List<Reservation> findFirstPageByUsername(
            @Param("username") String username,
            Pageable pageable
    );

    // First page with eventId filter
    @Query("SELECT r FROM Reservation r WHERE r.eventId = :eventId ORDER BY r.id ASC")
    List<Reservation> findFirstPageByEventId(
            @Param("eventId") String eventId,
            Pageable pageable
    );

    // First page with status filter
    @Query("SELECT r FROM Reservation r WHERE r.status = :status ORDER BY r.id ASC")
    List<Reservation> findFirstPageByStatus(
            @Param("status") Reservation.ReservationStatus status,
            Pageable pageable
    );

    // First page with multiple filters
    @Query("SELECT r FROM Reservation r WHERE " +
            "(:username IS NULL OR r.username = :username) " +
            "AND (:eventId IS NULL OR r.eventId = :eventId) " +
            "AND (:status IS NULL OR r.status = :status) " +
            "ORDER BY r.id ASC")
    List<Reservation> findFirstPageWithFilters(
            @Param("username") String username,
            @Param("eventId") String eventId,
            @Param("status") Reservation.ReservationStatus status,
            Pageable pageable
    );

    long countByUsername(String username);

    long countByEventId(String eventId);

    long countByStatus(Reservation.ReservationStatus status);
}