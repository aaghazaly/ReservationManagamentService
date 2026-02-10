package com.abdo.reservation_service.dto;



import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

// one class for all external api calls dto
public class ExternalDTO {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Event implements Serializable {

        private String id;
        private String name;
        private String description;
        @JsonProperty("venue_id") // Maps JSON "venue_id" to Java "venueId"
        private String venueId;
        @JsonProperty("date_time_from") // Maps JSON "date_time_from" to Java "startDate"
        private String startDate;
        @JsonProperty("date_time_to") // Maps JSON "date_time_to" to Java "endDate"
        private String endDate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EventsResponse implements Serializable {
        private List<Event> events;
        private Integer total;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Chair implements Serializable {
        private String id;
        @JsonProperty("number") // API sends "number", you likely want "chairNumber"
        private String chairNumber;
        private String categoryType;
        @JsonProperty("status")
        private String status;
        @JsonProperty("event_id") // Map snake_case
        private String eventId;
        @JsonProperty("venue_id") // Map snake_case
        private String venueId;
        @JsonProperty("reserved_by") // Map snake_case
        private String reservedBy;
        // Handle the nested category object
        @JsonProperty("category")
        private CategoryDTO category;

        // specific getter if your code relies on flattened "categoryType"
        public String getCategoryType() {
            return category != null ? category.getType() : null;
        }
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CategoryDTO implements Serializable {
        private String id;
        private String type;
        private Double price;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChairsResponse implements Serializable {
        private List<Chair> chairs;
        private Integer total;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateChairStatusRequest implements Serializable {
        @JsonProperty("status")
        private String status;
        @JsonProperty("reserved_by") // <--- THIS IS REQUIRED
        private String reservedBy;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CategoryPrice implements Serializable {
        private String categoryType;
        private Double price;
    }
}