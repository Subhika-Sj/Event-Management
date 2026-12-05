package com.eventManager.eventManagement.dto.admin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventStatsResponse {
    private Long eventId;
    private String eventTitle;
    private Integer totalRegistrations;
    private Integer confirmedRegistrations;
    private Integer waitlistedRegistrations;
    private Integer cancelledRegistrations;
    private Integer checkedInCount;
    private Integer remainingCapacity;
    private Double totalRevenue;
    private String checkInRate;
}