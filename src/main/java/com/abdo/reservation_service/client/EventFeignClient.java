package com.abdo.reservation_service.client;


import com.abdo.reservation_service.dto.ExternalDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = "event-service",
        url = "${external.api.base-url}",
        configuration = FeignClientConfig.class
)
public interface EventFeignClient {

    @GetMapping("/events/all")
    ExternalDTO.EventsResponse getEvents();
}