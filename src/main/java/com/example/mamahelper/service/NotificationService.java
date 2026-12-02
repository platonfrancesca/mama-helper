package com.example.mamahelper.service;

import com.example.mamahelper.controller.exceptions.ResourceNotFoundException;
import com.example.mamahelper.entity.Notification;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.repository.ChildRepository;
import com.example.mamahelper.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ChildRepository childRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository,
                               ChildRepository childRepository,
                               Clock clock) {
        this.notificationRepository = notificationRepository;
        this.childRepository = childRepository;
        this.clock = clock;
    }

    public Notification createNotification(Reminder reminder) {
        Notification notification = new Notification();
        notification.setMessage("Reminder: " + reminder.getTitle() + " is coming up!");
        notification.setCreatedAt(LocalDateTime.now(clock));
        notification.setReminder(reminder);

        return notificationRepository.save(notification);
    }

    public List<Notification> getNotifications(Long childId, Boolean read) {
        checkChildExists(childId);
        return notificationRepository.findFiltered(childId, read);
    }

    public long countUnread(Long childId) {
        checkChildExists(childId);
        return notificationRepository.countUnread(childId);
    }

    @Transactional
    public void markAllAsRead(Long childId) {
        checkChildExists(childId);
        List<Notification> unread = notificationRepository.findFiltered(childId, false);
        unread.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(unread);
    }

    public Notification getById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id " + id));
    }

    public Notification markAsRead(Long id) {
        Notification notification = getById(id);
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    public void deleteNotificationById(Long id) {
        notificationRepository.delete(getById(id));
    }

    private void checkChildExists(Long childId) {
        if (childId != null && !childRepository.existsById(childId)) {
            throw new ResourceNotFoundException("Child not found with id: " + childId);
        }
    }
}
