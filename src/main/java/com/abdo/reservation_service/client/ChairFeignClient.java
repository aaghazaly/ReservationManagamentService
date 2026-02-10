package com.abdo.reservation_service.client;


import com.abdo.reservation_service.dto.ExternalDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@FeignClient(
        name = "chair-service",
        url = "${external.api.base-url}",
        configuration = FeignClientConfig.class
)
public interface ChairFeignClient {

    // CHANGED: Return List<ExternalDTO.Chair> instead of ChairsResponse wrapper
    @GetMapping("/chairs/events/{eventId}/available")
    List<ExternalDTO.Chair> getAvailableChairs(@PathVariable("eventId") String eventId);

    @GetMapping("/chairs/{chairId}")
    ExternalDTO.Chair getChairDetails(@PathVariable("chairId") String chairId);

    // ADD: consumes = "application/json"
    @PatchMapping(value = "/chairs/{chairId}/status", consumes = "application/json")
    void updateChairStatus(
            @PathVariable("chairId") String chairId,
            @RequestHeader("X-Username") String username,
            @RequestHeader("X-User-Role") String userRole,
            @RequestBody ExternalDTO.UpdateChairStatusRequest request
    );

//    @PatchMapping("/chairs/{chairId}/status")
//    void updateChairStatus(
//            @PathVariable("chairId") String chairId,
//            @RequestHeader("X-Username") String username,
//            @RequestHeader("X-User-Role") String userRole,
//            @RequestBody ExternalDTO.UpdateChairStatusRequest request
//    );
}

