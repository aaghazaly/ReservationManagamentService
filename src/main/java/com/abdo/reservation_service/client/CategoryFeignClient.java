package com.abdo.reservation_service.client;


import com.abdo.reservation_service.dto.ExternalDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "category-service",
        url = "${external.api.base-url}",
        configuration = FeignClientConfig.class
)
public interface CategoryFeignClient {

    @GetMapping("/categories/type/{categoryType}/price")
    ExternalDTO.CategoryPrice getCategoryPrice(@PathVariable("categoryType") String categoryType);
}