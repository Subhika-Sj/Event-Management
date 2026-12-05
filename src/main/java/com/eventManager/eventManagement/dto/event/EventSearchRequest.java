package com.eventManager.eventManagement.dto.event;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Data
public class EventSearchRequest {
    private String title;
    private String venue;
    private Double minPrice;
    private Double maxPrice;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime toDate;

    private Integer page = 0;
    private Integer size = 10;
    private String sortBy = "eventDate";
    private String sortDir = "asc";
}