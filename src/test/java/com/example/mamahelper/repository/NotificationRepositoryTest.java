package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Child;
import com.example.mamahelper.entity.Notification;
import com.example.mamahelper.entity.Reminder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class NotificationRepositoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    @Autowired
    private ChildRepository childRepository;

    private Child maria;
    private Child ana;
    private Notification mariaOldRead;
    private Notification mariaNewUnread;
    private Notification anaUnread;

    @BeforeEach
    void setUp() {
        maria = childRepository.save(new Child(null, "Maria", LocalDate.of(2026, 1, 1)));
        ana = childRepository.save(new Child(null, "Ana", LocalDate.of(2024, 1, 1)));

        mariaOldRead = save(maria, NOW.minusHours(2), true);
        mariaNewUnread = save(maria, NOW, false);
        anaUnread = save(ana, NOW.minusHours(1), false);
    }

    @Test
    void shouldReturnAllNotificationsNewestFirstWithoutFilters() {
        assertEquals(List.of(mariaNewUnread, anaUnread, mariaOldRead),
                notificationRepository.findFiltered(null, null));
    }

    @Test
    void shouldFilterByChild() {
        assertEquals(List.of(mariaNewUnread, mariaOldRead),
                notificationRepository.findFiltered(maria.getId(), null));
    }

    @Test
    void shouldFilterByReadState() {
        assertEquals(List.of(mariaNewUnread, anaUnread),
                notificationRepository.findFiltered(null, false));
    }

    @Test
    void shouldFilterByChildAndReadState() {
        assertEquals(List.of(mariaNewUnread),
                notificationRepository.findFiltered(maria.getId(), false));
    }

    @Test
    void shouldCountUnread() {
        assertEquals(2, notificationRepository.countUnread(null));
        assertEquals(1, notificationRepository.countUnread(ana.getId()));
    }

    private Notification save(Child child, LocalDateTime createdAt, boolean read) {
        Reminder reminder = new Reminder();
        reminder.setTitle("Bath time");
        reminder.setTime(NOW.plusDays(1));
        reminder.setChild(child);
        reminderRepository.save(reminder);

        Notification notification = new Notification();
        notification.setMessage("Reminder: Bath time is coming up!");
        notification.setCreatedAt(createdAt);
        notification.setRead(read);
        notification.setReminder(reminder);
        return notificationRepository.save(notification);
    }
}
