package com.eventManager.eventManagement.dto.ticket;
import com.eventManager.eventManagement.entity.Ticket;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponse {
    private Long id;
    private String token;
    private String eventTitle;
    private String userName;
    private String userEmail;
    private Ticket.TicketStatus status;
    private LocalDateTime issuedAt;
}