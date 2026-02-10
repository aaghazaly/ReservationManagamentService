package com.abdo.reservation_service.service;


import com.abdo.reservation_service.client.CategoryFeignClient;
import com.abdo.reservation_service.client.ChairFeignClient;
import com.abdo.reservation_service.client.EventFeignClient;
import com.abdo.reservation_service.dto.*;
import com.abdo.reservation_service.entity.Reservation;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExternalApiService {

    private final EventFeignClient eventFeignClient;
    private final ChairFeignClient chairFeignClient;
    private final CategoryFeignClient categoryFeignClient;

    @Cacheable(value = "events", unless = "#result == null || #result.isEmpty()")
    public List<ExternalDTO.Event> getEvents() {
        try {


            ExternalDTO.EventsResponse response = eventFeignClient.getEvents();
             log.info("EventsResponse : {}", response);
            if (response != null && response.getEvents() != null) {
                log.info("Fetched {} events", response.getEvents().size());
                return response.getEvents();
            }

            return Collections.emptyList();
        } catch (FeignException e) {
            log.error("Error fetching events: status={}, message={}",
                    e.status(), e.getMessage(), e);
            throw new RuntimeException("Failed to fetch events: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error fetching events: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to fetch events", e);
        }
    }

    @Cacheable(value = "chairs", key = "#eventId", unless = "#result == null || #result.isEmpty()")
    public List<ExternalDTO.Chair> getAvailableChairs(String eventId) {
        try {
            log.info("Fetching available chairs for event: {}", eventId);

            // CHANGED: Receive List directly
            List<ExternalDTO.Chair> chairs = chairFeignClient.getAvailableChairs(eventId);

            if (chairs != null && !chairs.isEmpty()) {
                log.info("Fetched {} available chairs for event {}", chairs.size(), eventId);
                return chairs;
            }

            return Collections.emptyList();
        } catch (FeignException e) {
            log.error("Error fetching available chairs for event {}: status={}, message={}",
                    eventId, e.status(), e.getMessage(), e);
            throw new RuntimeException("Failed to fetch available chairs: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error fetching available chairs for event {}: {}",
                    eventId, e.getMessage(), e);
            throw new RuntimeException("Failed to fetch available chairs", e);
        }
    }

    @Cacheable(value = "categories", key = "#categoryType", unless = "#result == null")
    public ExternalDTO.CategoryPrice getCategoryPrice(Reservation.CategoryType categoryType) {
        try {
            log.info("Fetching price for category: {}", categoryType);

            ExternalDTO.CategoryPrice response = categoryFeignClient.getCategoryPrice(categoryType.name());

            if (response != null) {
                log.info("Fetched price {} for category {}",
                        response.getPrice(), categoryType);
                return response;
            }

            throw new RuntimeException("No price data received for category: " + categoryType);
        } catch (FeignException e) {
            log.error("Error fetching price for category {}: status={}, message={}",
                    categoryType, e.status(), e.getMessage(), e);
            throw new RuntimeException("Failed to fetch category price: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error fetching price for category {}: {}",
                    categoryType, e.getMessage(), e);
            throw new RuntimeException("Failed to fetch category price", e);
        }
    }

    public boolean updateChairStatus(String chairId, String status, String username, String userRole) {
        try {
            log.info("Updating chair {} status to {} by user {}", chairId, status, username);

            ExternalDTO.UpdateChairStatusRequest request = ExternalDTO.UpdateChairStatusRequest.builder()
                    .status(status)
                    .reservedBy(username)
                    .build();

            // CHANGED: Convert role to lowercase (USER -> user) to match the working curl example
            String normalizedRole = (userRole != null) ? userRole.toLowerCase() : "user";

            chairFeignClient.updateChairStatus(chairId, username, normalizedRole, request);

            log.info("Chair {} status updated successfully", chairId);
            return true;

        } catch (FeignException e) {
            log.error("Error updating chair {} status: status={}, message={}",
                    chairId, e.status(), e.getMessage(), e);
            return false;
        } catch (Exception e) {
            log.error("Unexpected error updating chair {} status: {}",
                    chairId, e.getMessage(), e);
            return false;
        }
    }

    public ExternalDTO.Chair getChairDetails(String chairId) {
        try {
            log.info("Fetching chair details for chair: {}", chairId);

            ExternalDTO.Chair chair = chairFeignClient.getChairDetails(chairId);

            if (chair != null) {
                log.info("Fetched details for chair: {}", chairId);
                return chair;
            }

            throw new RuntimeException("Chair not found: " + chairId);
        } catch (FeignException e) {
            log.error("Error fetching chair {} details: status={}, message={}",
                    chairId, e.status(), e.getMessage(), e);
            throw new RuntimeException("Failed to fetch chair details: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error fetching chair {} details: {}",
                    chairId, e.getMessage(), e);
            throw new RuntimeException("Failed to fetch chair details", e);
        }
    }
}