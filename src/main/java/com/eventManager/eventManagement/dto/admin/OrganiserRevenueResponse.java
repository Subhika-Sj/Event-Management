package com.eventManager.eventManagement.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganiserRevenueResponse {
    private Long organiserId;
    private String organiserName;
    private String organiserEmail;
    private Integer totalEvents;
    private Integer totalConfirmedRegistrations;
    private Double totalRevenue;
}