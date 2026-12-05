package com.eventManager.eventManagement.dto.registration;

import com.eventManager.eventManagement.entity.Registration;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationResponse {
    private Long id;
    private String eventTitle;
    private String userName;
    private String userEmail;
    private Registration.RegistrationStatus status;
    private LocalDateTime registeredAt;
}