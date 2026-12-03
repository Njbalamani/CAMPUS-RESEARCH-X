package com.campusresearchx.crx.notifications;

import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import com.campusresearchx.crx.common.DomainEnums.NotificationType;
import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.milestones.Milestone;
import com.campusresearchx.crx.milestones.MilestoneRepository;
import com.campusresearchx.crx.milestones.MilestoneService;
import com.campusresearchx.crx.patents.Patent;
import com.campusresearchx.crx.patents.PatentRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final MilestoneRepository milestoneRepository;
    private final MilestoneService milestoneService;
    private final PatentRepository patentRepository;
    private final long milestoneLookaheadDays;
    private final long patentExpiryLookaheadDays;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               MilestoneRepository milestoneRepository, MilestoneService milestoneService,
                               PatentRepository patentRepository,
                               @Value("${app.notifications.milestone-lookahead-days:7}") long milestoneLookaheadDays,
                               @Value("${app.notifications.patent-expiry-lookahead-days:90}") long patentExpiryLookaheadDays) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.milestoneRepository = milestoneRepository;
        this.milestoneService = milestoneService;
        this.patentRepository = patentRepository;
        this.milestoneLookaheadDays = milestoneLookaheadDays;
        this.patentExpiryLookaheadDays = patentExpiryLookaheadDays;
    }

    @Transactional(readOnly = true)
    public List<Notification> findAllForCurrentUser(String email) {
        User user = getUser(email);
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(user.id);
    }

    @Transactional(readOnly = true)
    public long unreadCount(String email) {
        User user = getUser(email);
        return notificationRepository.countByRecipientIdAndReadFalse(user.id);
    }

    @Transactional
    public Notification markRead(String email, Long id) {
        Notification notification = getNotification(id);
        if (!notification.recipient.email.equalsIgnoreCase(email)) {
            throw new ResourceNotFoundException("Notification", id);
        }
        notification.read = true;
        return notificationRepository.save(notification);
    }

    @Transactional
    public int markAllRead(String email) {
        List<Notification> notifications = findAllForCurrentUser(email);
        notifications.forEach(notification -> notification.read = true);
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    @Transactional
    public void create(User recipient, String title, String message, NotificationType type, LocalDate dueDate,
                       String entityType, String entityId) {
        if (recipient == null) {
            return;
        }
        Notification notification = new Notification();
        notification.recipient = recipient;
        notification.title = title;
        notification.message = message;
        notification.type = type;
        notification.dueDate = dueDate;
        notification.relatedEntityType = entityType;
        notification.relatedEntityId = entityId;
        notification.createdAt = Instant.now();
        notificationRepository.save(notification);
    }

    @Transactional
    public int generateReminders() {
        int created = milestoneService.markOverdueMilestones();
        LocalDate today = LocalDate.now();
        LocalDate milestoneLimit = today.plusDays(milestoneLookaheadDays);
        List<Milestone> milestones = milestoneRepository.findAll();
        for (Milestone milestone : milestones) {
            if (milestone.dueDate == null || milestone.status == MilestoneStatus.APPROVED) {
                continue;
            }
            boolean dueSoon = !milestone.dueDate.isBefore(today) && !milestone.dueDate.isAfter(milestoneLimit);
            boolean overdue = milestone.dueDate.isBefore(today);
            if (dueSoon || overdue) {
                NotificationType type = overdue ? NotificationType.MILESTONE_OVERDUE : NotificationType.MILESTONE_DUE;
                String title = overdue ? "Overdue milestone" : "Milestone due soon";
                create(recipientForResearcher(milestone.owner), title,
                        milestone.title + " for project " + milestone.project.code + " is due on " + milestone.dueDate,
                        type, milestone.dueDate, "Milestone", String.valueOf(milestone.id));
            }
        }
        List<Patent> patents = patentRepository.findByExpiryDateBetweenAndStatusNotIn(today,
                today.plusDays(patentExpiryLookaheadDays), List.of(PatentStatus.EXPIRED, PatentStatus.REJECTED));
        for (Patent patent : patents) {
            User recipient = userRepository.findByEmail("finance@campusresearchx.edu").orElse(null);
            create(recipient, "Patent expiry reminder",
                    "Patent " + patent.applicationNumber + " expires on " + patent.expiryDate,
                    NotificationType.PATENT_EXPIRY, patent.expiryDate, "Patent", String.valueOf(patent.id));
        }
        return created;
    }

    private User recipientForResearcher(com.campusresearchx.crx.researchers.Researcher researcher) {
        if (researcher == null || researcher.user == null) {
            return null;
        }
        return researcher.user;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Notification getNotification(Long id) {
        return notificationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification", id));
    }
}
