package com.eventManager.eventManagement.service;

import com.eventManager.eventManagement.entity.EmailRetryQueue;
import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.Registration;
import com.eventManager.eventManagement.repository.EmailRetryQueueRepository;
import com.eventManager.eventManagement.repository.EventRepository;
import com.eventManager.eventManagement.repository.RegistrationRepository;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final EmailRetryQueueRepository emailRetryQueueRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;

    public EmailService(JavaMailSender mailSender,
                        EmailRetryQueueRepository emailRetryQueueRepository, EventRepository eventRepository, RegistrationRepository registrationRepository) {
        this.mailSender = mailSender;
        this.emailRetryQueueRepository = emailRetryQueueRepository;
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
    }

    @Async
    public void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            // Save to retry queue on failure
            EmailRetryQueue retryEmail = EmailRetryQueue.builder()
                    .recipient(to)
                    .subject(subject)
                    .body(body)
                    .attempts(1)
                    .status(EmailRetryQueue.EmailStatus.PENDING)
                    .nextRetryAt(LocalDateTime.now().plusMinutes(5))
                    .build();
            emailRetryQueueRepository.save(retryEmail);
        }
    }

    @Async
    public void sendVerificationEmail(String to, String token) {
        String subject = "Verify your email";
        String body = "Click the link to verify your email:\n\n"
                + "http://localhost:8080/api/auth/verify-email?token="
                + token
                + "\n\nThis link expires in 15 minutes.";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendRegistrationConfirmationEmail(String to,
                                                  String eventTitle) {
        String subject = "Registration Confirmed - " + eventTitle;
        String body = "Your registration for " + eventTitle
                + " has been confirmed!\n\n"
                + "Thank you for registering.";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendWaitlistEmail(String to, String eventTitle) {
        String subject = "Waitlisted - " + eventTitle;
        String body = "You have been added to the waitlist for "
                + eventTitle
                + ".\n\nWe will notify you if a seat becomes available.";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendCancellationEmail(String to, String eventTitle) {
        String subject = "Registration Cancelled - " + eventTitle;
        String body = "Your registration for " + eventTitle
                + " has been cancelled.";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendWaitlistPromotionEmail(String to, String eventTitle) {
        String subject = "Good news! You got a seat - " + eventTitle;
        String body = "A seat has become available for "
                + eventTitle
                + "!\n\nYour registration has been confirmed.";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendEventReminderEmail(String to, String eventTitle,
                                       LocalDateTime eventDate) {
        String subject = "Reminder: " + eventTitle + " is tomorrow!";
        String body = "This is a reminder that you have an upcoming event:\n\n"
                + "Event: " + eventTitle + "\n"
                + "Date: " + eventDate.toString() + "\n\n"
                + "We look forward to seeing you there!";
        sendEmail(to, subject, body);
    }

    @Async
    public void sendPasswordResetEmail(String to, String token) {
        String subject = "Password Reset Request";
        String body = "Click the link to reset your password:\n\n"
                + "http://localhost:8080/api/auth/reset-password?token="
                + token
                + "\n\nThis link expires in 15 minutes."
                + "\n\nIf you did not request this, ignore this email.";
        sendEmail(to, subject, body);
    }

    // Runs every 5 minutes — retries failed emails
    @Scheduled(fixedRate = 300000)
    public void retryFailedEmails() {
        List<EmailRetryQueue> failedEmails = emailRetryQueueRepository
                .findByStatusAndNextRetryAtBefore(
                        EmailRetryQueue.EmailStatus.PENDING,
                        LocalDateTime.now()
                );

        for (EmailRetryQueue email : failedEmails) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email.getRecipient());
                message.setSubject(email.getSubject());
                message.setText(email.getBody());
                mailSender.send(message);

                email.setStatus(EmailRetryQueue.EmailStatus.SENT);
                emailRetryQueueRepository.save(email);

            } catch (Exception e) {
                email.setAttempts(email.getAttempts() + 1);
                if (email.getAttempts() >= 3) {
                    email.setStatus(EmailRetryQueue.EmailStatus.FAILED);
                } else {
                    email.setNextRetryAt(LocalDateTime.now().plusMinutes(5));
                }
                emailRetryQueueRepository.save(email);
            }
        }
    }

    // Runs every day at 9AM — sends 24 hour reminders
    @Scheduled(cron = "0 0 9 * * *")
    public void send24HourReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next24Hours = now.plusHours(24);

        // Find all published events happening in next 24 hours
        eventRepository.findByStatus(Event.EventStatus.PUBLISHED)
                .stream()
                .filter(event -> event.getEventDate().isAfter(now)
                        && event.getEventDate().isBefore(next24Hours))
                .forEach(event -> {
                    // Get all confirmed registrations for this event
                    registrationRepository.findAll()
                            .stream()
                            .filter(r -> r.getEvent().getId()
                                    .equals(event.getId()))
                            .filter(r -> r.getStatus() ==
                                    Registration.RegistrationStatus.CONFIRMED)
                            .forEach(registration -> {
                                sendEventReminderEmail(
                                        registration.getUser().getEmail(),
                                        event.getTitle(),
                                        event.getEventDate()
                                );
                            });
                });
    }
}