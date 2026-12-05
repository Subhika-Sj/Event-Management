package com.eventManager.eventManagement.dto.event;
import com.eventManager.eventManagement.entity.Event;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {

    private Long id;
    private String title;
    private String description;
    private String venue;
    private LocalDateTime eventDate;
    private Integer maxCapacity;
    private Double price;
    private Event.EventStatus status;
    private String organiserName;
    private String organiserEmail;
    private LocalDateTime createdAt;
}
