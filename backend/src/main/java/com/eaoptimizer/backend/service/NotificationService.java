package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.entity.Allocation;
import com.eaoptimizer.backend.entity.AllocationRun;
import com.eaoptimizer.backend.entity.ReallocationOffer;
import com.eaoptimizer.backend.enums.AllocationStatus;
import com.eaoptimizer.backend.repository.AllocationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * FR-21: notifies each student of their allocation outcome, including the
 * preference rank they received. FR-15: notifies a student when a
 * reallocation offer is made and how long they have to respond.
 *
 * Runs @Async (enabled via @EnableAsync on BackendApplication) so that
 * finalizing an allocation for hundreds/thousands of students doesn't make
 * the admin's HTTP request block on one SMTP round-trip per student.
 *
 * Failures are logged, not thrown: a failed notification email should
 * never roll back the allocation transaction itself (the allocation is
 * already committed by the time this runs) or block other students from
 * being notified.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender mailSender;
    private final AllocationRepository allocationRepository;

    private static final DateTimeFormatter DEADLINE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.ROOT);

    @Async
    @Transactional(readOnly = true)
    public void notifyAllocationResults(AllocationRun run) {
        for (Allocation allocation : allocationRepository.findByRun(run)) {
            try {
                sendAllocationEmail(allocation);
            } catch (Exception ex) {
                log.warn("Failed to send allocation notification to student {}: {}",
                        allocation.getStudent().getId(), ex.getMessage(), ex);
            }
        }
    }

    @Async
    @Transactional(readOnly = true)
    public void notifyReallocationOffer(ReallocationOffer offer) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(offer.getStudent().getEmail());
            message.setSubject("A seat has opened up: " + offer.getElective().getTitle());
            message.setText(String.format(
                    "Hi %s,%n%nA seat in \"%s\" has become available and is being offered to you " +
                    "based on your waitlist position.%n%nPlease respond by %s or the offer will expire " +
                    "and move to the next student.%n%nLog in to accept or decline this offer.",
                    offer.getStudent().getName(),
                    offer.getElective().getTitle(),
                    offer.getResponseDeadline().format(DEADLINE_FORMAT)
            ));
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("Failed to send reallocation offer notification to student {}: {}",
                    offer.getStudent().getId(), ex.getMessage(), ex);
        }
    }

    private void sendAllocationEmail(Allocation allocation) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(allocation.getStudent().getEmail());

        if (allocation.getStatus() == AllocationStatus.ALLOCATED) {
            message.setSubject("Your elective allocation result: " + allocation.getElective().getTitle());
            message.setText(String.format(
                    "Hi %s,%n%nYou have been allocated to \"%s\", which was your #%d ranked choice.%n%n" +
                    "Log in to view your full allocation details.",
                    allocation.getStudent().getName(),
                    allocation.getElective().getTitle(),
                    allocation.getRankReceived()
            ));
        } else {
            message.setSubject("Your elective allocation result: Waitlisted");
            message.setText(String.format(
                    "Hi %s,%n%nWe were unable to allocate you to any of your ranked electives this cycle. " +
                    "You have been placed on the waitlist and will be notified automatically if a seat opens up.%n%n" +
                    "Log in to view your waitlist status.",
                    allocation.getStudent().getName()
            ));
        }

        mailSender.send(message);
    }
}
