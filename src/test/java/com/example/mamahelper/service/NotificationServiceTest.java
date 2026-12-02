package com.example.mamahelper.service;

import com.example.mamahelper.controller.exceptions.ResourceNotFoundException;
import com.example.mamahelper.entity.Notification;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.repository.ChildRepository;
import com.example.mamahelper.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

class NotificationServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 9, 0);

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private ChildRepository childRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        openMocks(this);
        Clock fixedClock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        notificationService = new NotificationService(notificationRepository, childRepository, fixedClock);
    }

    @Test
    void shouldCreateNotification() {
        Reminder reminder = new Reminder();
        reminder.setTitle("Bath Time");

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification notification = notificationService.createNotification(reminder);

        assertNotNull(notification);
        assertEquals("Reminder: Bath Time is coming up!", notification.getMessage());
        assertSame(reminder, notification.getReminder());
        assertEquals(NOW, notification.getCreatedAt());

        verify(notificationRepository, times(1)).save(notification);
    }

    @Test
    void shouldReturnAllNotificationsWhenNoFilterIsGiven() {
        List<Notification> notifications = List.of(new Notification(), new Notification());
        when(notificationRepository.findFiltered(null, null)).thenReturn(notifications);

        List<Notification> results = notificationService.getNotifications(null, null);

        assertEquals(2, results.size());
        verifyNoInteractions(childRepository);
    }

    @Test
    void shouldReturnUnreadNotificationsOfOneChild() {
        List<Notification> notifications = List.of(new Notification());
        when(childRepository.existsById(1L)).thenReturn(true);
        when(notificationRepository.findFiltered(1L, false)).thenReturn(notifications);

        List<Notification> results = notificationService.getNotifications(1L, false);

        assertEquals(notifications, results);
    }

    @Test
    void shouldThrowWhenFilteringByMissingChild() {
        when(childRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> notificationService.getNotifications(999L, null));

        verify(notificationRepository, never()).findFiltered(any(), any());
    }

    @Test
    void shouldCountUnreadNotifications() {
        when(notificationRepository.countUnread(null)).thenReturn(3L);

        assertEquals(3L, notificationService.countUnread(null));
    }

    @Test
    void shouldCountUnreadNotificationsOfOneChild() {
        when(childRepository.existsById(1L)).thenReturn(true);
        when(notificationRepository.countUnread(1L)).thenReturn(2L);

        assertEquals(2L, notificationService.countUnread(1L));
    }

    @Test
    void shouldThrowWhenCountingForMissingChild() {
        when(childRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> notificationService.countUnread(999L));
    }

    @Test
    void shouldMarkAllUnreadNotificationsOfOneChildAsRead() {
        Notification first = new Notification();
        Notification second = new Notification();
        List<Notification> unread = List.of(first, second);
        when(childRepository.existsById(1L)).thenReturn(true);
        when(notificationRepository.findFiltered(1L, false)).thenReturn(unread);

        notificationService.markAllAsRead(1L);

        assertTrue(first.isRead());
        assertTrue(second.isRead());
        verify(notificationRepository).saveAll(unread);
    }

    @Test
    void shouldThrowWhenMarkingAllAsReadForMissingChild() {
        when(childRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> notificationService.markAllAsRead(999L));

        verify(notificationRepository, never()).saveAll(any());
    }

    @Test
    void shouldReturnNotificationById() {
        Notification notification = new Notification();
        var testId = 1L;
        notification.setId(testId);

        when(notificationRepository.findById(testId))
                .thenReturn(Optional.of(notification));

        Notification result = notificationService.getById(testId);

        assertNotNull(result);
        assertEquals(testId, result.getId());

        verify(notificationRepository).findById(testId);
    }

    @Test
    void shouldThrowExceptionWhenNotificationNotFoundById() {
        Long testId = 999L;

        when(notificationRepository.findById(testId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> notificationService.getById(testId));

        verify(notificationRepository).findById(testId);
    }

    @Test
    void shouldMarkNotificationAsRead() {
        Notification notification = new Notification();
        notification.setMessage("Bath Time");
        notification.setRead(false);

        Long notificationId = 1L;

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = notificationService.markAsRead(notificationId);

        assertTrue(result.isRead());

        verify(notificationRepository, times(1)).findById(notificationId);
        verify(notificationRepository, times(1)).save(notification);
    }

    @Test
    void shouldThrowExceptionWhenNotificationNotFound() {
        Long notificationId = 987L;

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> notificationService.markAsRead(notificationId));

        assertEquals("Notification not found with id " + notificationId, exception.getMessage());

        verify(notificationRepository, times(1)).findById(notificationId);
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void shouldDeleteNotificationById() {
        Long notificationId = 1L;
        Notification notification = new Notification();
        notification.setId(notificationId);

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));

        notificationService.deleteNotificationById(notificationId);

        verify(notificationRepository).findById(notificationId);
        verify(notificationRepository).delete(notification);
    }
}