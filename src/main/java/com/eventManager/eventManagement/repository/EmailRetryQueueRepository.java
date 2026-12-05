package com.eventManager.eventManagement.repository;

import com.eventManager.eventManagement.entity.EmailRetryQueue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmailRetryQueueRepository extends JpaRepository<EmailRetryQueue, Long> {
    List<EmailRetryQueue> findByStatusAndNextRetryAtBefore(
            EmailRetryQueue.EmailStatus status,
            LocalDateTime time
    );
}