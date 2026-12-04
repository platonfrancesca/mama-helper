package com.example.mamahelper.service;

import com.example.mamahelper.controller.exceptions.InvalidRequestException;
import com.example.mamahelper.controller.exceptions.ResourceNotFoundException;
import com.example.mamahelper.entity.Child;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.ReminderCompletion;
import com.example.mamahelper.entity.RepeatPattern;
import com.example.mamahelper.repository.CompletionDate;
import com.example.mamahelper.repository.ChildRepository;
import com.example.mamahelper.repository.NotificationRepository;
import com.example.mamahelper.repository.ReminderCompletionRepository;
import com.example.mamahelper.repository.ReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReminderServiceTest {

    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private ChildRepository childRepository;

    @Mock
    private ReminderCompletionRepository completionRepository;

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private ReminderService reminderService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        Clock fixedClock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        reminderService = new ReminderService(reminderRepository, childRepository,
                notificationRepository, completionRepository, fixedClock);
    }

    @Test
    void shouldResetNotificationWhenReminderTimeChanges() {
        Reminder reminder = new Reminder();
        reminder.setTitle("Bath Time");
        reminder.setNotificationSent(true);

        LocalDateTime oldTime = LocalDateTime.of(2026, 10, 29, 14, 0);
        LocalDateTime newTime = LocalDateTime.of(2026, 10, 29, 15, 0);

        reminder.setTime(oldTime);

        when(reminderRepository.findById(1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reminder updatedReminder = new Reminder();
        updatedReminder.setTitle("Bath Time");
        updatedReminder.setDescription("Updated description");
        updatedReminder.setTime(newTime);

        reminderService.updateReminder(1L, updatedReminder);

        assertFalse(reminder.isNotificationSent());
    }

    @Test
    void shouldNotResetNotificationWhenOnlyTitleChanges() {
        Reminder reminder = new Reminder();
        reminder.setTitle("Bath Time");
        reminder.setNotificationSent(true);

        LocalDateTime oldTime = LocalDateTime.of(2026, 10, 29, 14, 0);
        reminder.setTime(oldTime);

        when(reminderRepository.findById(1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reminder updatedReminder = new Reminder();
        updatedReminder.setTitle("Evening Bath");
        updatedReminder.setTime(oldTime);

        reminderService.updateReminder(1L, updatedReminder);

        assertTrue(reminder.isNotificationSent());
    }

    @Test
    void shouldThrowExceptionWhenReminderDoesNotExistById() {
        var reminderId = 1L;
        when(reminderRepository.findById(reminderId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> reminderService.updateReminder(reminderId, new Reminder()));

        assertEquals("Reminder not found with id: " + reminderId, exception.getMessage());

        verify(reminderRepository, times(1)).findById(reminderId);
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    @Test
    void shouldNotChangeNotificationSentIfNewTimeIsEqualToOldTime() {
        Reminder reminder = new Reminder();
        reminder.setId(1L);
        reminder.setTitle("Bath Time");
        reminder.setNotificationSent(true);

        LocalDateTime reminderTime = LocalDateTime.of(2026, 10, 29, 20, 0);
        reminder.setTime(reminderTime);

        Reminder updatedReminder = new Reminder();
        updatedReminder.setTitle("Evening Bath");
        updatedReminder.setTime(reminderTime);

        when(reminderRepository.findById(1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        reminderService.updateReminder(1L, updatedReminder);

        assertTrue(reminder.isNotificationSent());
    }

    @Test
    void shouldMoveNewWeeklyReminderToItsFirstChosenDay() {
        // 2026-12-01 is a Tuesday; the bath is on Thursdays
        Reminder bath = new Reminder();
        bath.setTitle("Bath time");
        bath.setTime(LocalDateTime.of(2026, 12, 1, 19, 0));
        bath.setRepeat(RepeatPattern.WEEKLY);
        bath.setDays(new HashSet<>(Set.of(DayOfWeek.THURSDAY)));

        when(childRepository.findById(1L))
                .thenReturn(Optional.of(new Child(1L, "Maria", LocalDate.of(2026, 1, 1))));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reminder saved = reminderService.createReminder(bath, 1L);

        assertEquals(LocalDateTime.of(2026, 12, 3, 19, 0), saved.getTime());
    }

    @Test
    void shouldKeepTimeOfNewOneTimeReminder() {
        LocalDateTime doctorTime = LocalDateTime.of(2026, 12, 1, 9, 30);
        Reminder doctor = new Reminder();
        doctor.setTitle("Doctor");
        doctor.setTime(doctorTime);

        when(childRepository.findById(1L))
                .thenReturn(Optional.of(new Child(1L, "Maria", LocalDate.of(2026, 1, 1))));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(doctorTime, reminderService.createReminder(doctor, 1L).getTime());
    }

    @Test
    void shouldApplyNewRepeatPatternAndResetNotificationWhenRepeatChanges() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 8, 0);
        Reminder vitamins = new Reminder();
        vitamins.setTitle("Vitamins");
        vitamins.setTime(time);
        vitamins.setNotificationSent(true);

        when(reminderRepository.findById(1L)).thenReturn(Optional.of(vitamins));
        when(reminderRepository.save(any(Reminder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reminder updated = new Reminder();
        updated.setTitle("Vitamins");
        updated.setTime(time);
        updated.setRepeat(RepeatPattern.DAILY);
        updated.setEndDate(LocalDate.of(2027, 3, 31));

        reminderService.updateReminder(1L, updated);

        assertEquals(RepeatPattern.DAILY, vitamins.getRepeat());
        assertEquals(LocalDate.of(2027, 3, 31), vitamins.getEndDate());
        assertFalse(vitamins.isNotificationSent());
    }

    @Test
    void shouldDeleteNotificationsBeforeDeletingReminder() {
        Long reminderId = 1L;
        when(reminderRepository.existsById(reminderId)).thenReturn(true);

        reminderService.deleteReminder(reminderId);

        InOrder inOrder = inOrder(notificationRepository, completionRepository, reminderRepository);
        inOrder.verify(notificationRepository).deleteByReminderId(reminderId);
        inOrder.verify(completionRepository).deleteByReminderId(reminderId);
        inOrder.verify(reminderRepository).deleteById(reminderId);
    }

    @Test
    void shouldThrowResourceNotFoundExceptionAndDeleteNothingWhenReminderDoesNotExist() {
        Long reminderId = 999L;
        when(reminderRepository.existsById(reminderId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> reminderService.deleteReminder(reminderId));

        verify(notificationRepository, never()).deleteByReminderId(any());
        verify(completionRepository, never()).deleteByReminderId(any());
        verify(reminderRepository, never()).deleteById(any());
    }

    @Test
    void shouldReturnAllRemindersSoonestFirstWhenNoChildIsGiven() {
        List<Reminder> reminders = List.of(new Reminder());
        when(reminderRepository.findAllByOrderByTimeAsc()).thenReturn(reminders);

        assertEquals(reminders, reminderService.getReminders(null));
        verifyNoInteractions(childRepository);
    }

    @Test
    void shouldReturnRemindersOfOneChild() {
        List<Reminder> reminders = List.of(new Reminder());
        when(childRepository.existsById(1L)).thenReturn(true);
        when(reminderRepository.findByChildIdOrderByTimeAsc(1L)).thenReturn(reminders);

        assertEquals(reminders, reminderService.getReminders(1L));
    }

    @Test
    void shouldThrowWhenListingRemindersOfMissingChild() {
        when(childRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> reminderService.getReminders(999L));

        verify(reminderRepository, never()).findByChildIdOrderByTimeAsc(any());
    }

    @Test
    void shouldSaveCompletionWithTodayAsCompletedAt() {
        Reminder daily = reminder(RepeatPattern.DAILY);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(daily));

        reminderService.markDone(1L, TODAY);

        verify(completionRepository).save(new ReminderCompletion(null, daily, TODAY, NOW));
    }

    @Test
    void shouldAllowMarkingAPastOccurrence() {
        Reminder daily = reminder(RepeatPattern.DAILY);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(daily));

        reminderService.markDone(1L, TODAY.minusDays(1));

        verify(completionRepository).save(new ReminderCompletion(null, daily, TODAY.minusDays(1), NOW));
    }

    @Test
    void shouldNotSaveTwiceWhenAlreadyDone() {
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder(RepeatPattern.DAILY)));
        when(completionRepository.existsByReminderIdAndDate(1L, TODAY)).thenReturn(true);

        reminderService.markDone(1L, TODAY);

        verify(completionRepository, never()).save(any());
    }

    @Test
    void shouldRejectAFutureDate() {
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder(RepeatPattern.DAILY)));

        assertThrows(InvalidRequestException.class, () -> reminderService.markDone(1L, TODAY.plusDays(1)));
        verify(completionRepository, never()).save(any());
    }

    @Test
    void shouldRejectADayAWeeklyReminderDoesNotOccurOn() {
        Reminder weekly = reminder(RepeatPattern.WEEKLY);
        weekly.setDays(Set.of(TODAY.getDayOfWeek()));
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(weekly));

        assertThrows(InvalidRequestException.class, () -> reminderService.markDone(1L, TODAY.minusDays(1)));
        verify(completionRepository, never()).save(any());
    }

    @Test
    void shouldRejectADayAfterTheEndDate() {
        Reminder daily = reminder(RepeatPattern.DAILY);
        daily.setEndDate(TODAY.minusDays(2));
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(daily));

        assertThrows(InvalidRequestException.class, () -> reminderService.markDone(1L, TODAY.minusDays(1)));
    }

    @Test
    void shouldOnlyAcceptItsOwnDayForAOneTimeReminder() {
        Reminder once = reminder(RepeatPattern.NONE);
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(once));

        reminderService.markDone(1L, TODAY);
        assertThrows(InvalidRequestException.class, () -> reminderService.markDone(1L, TODAY.minusDays(1)));
    }

    @Test
    void shouldThrowNotFoundWhenMarkingAMissingReminder() {
        when(reminderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reminderService.markDone(999L, TODAY));
    }

    @Test
    void shouldDeleteTheCompletionWhenUnmarking() {
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder(RepeatPattern.DAILY)));

        reminderService.unmarkDone(1L, TODAY);

        verify(completionRepository).deleteByReminderIdAndDate(1L, TODAY);
    }

    @Test
    void shouldThrowNotFoundWhenUnmarkingAMissingReminder() {
        when(reminderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> reminderService.unmarkDone(999L, TODAY));
        verify(completionRepository, never()).deleteByReminderIdAndDate(any(), any());
    }

    @Test
    void shouldGroupRecentCompletedDatesByReminderInOneQuery() {
        Reminder vitamins = reminder(RepeatPattern.DAILY);
        Reminder bath = reminder(RepeatPattern.DAILY);
        bath.setId(2L);
        when(completionRepository.findDates(List.of(1L, 2L), TODAY.minusDays(7), TODAY)).thenReturn(List.of(
                new CompletionDate(1L, TODAY.minusDays(1)),
                new CompletionDate(1L, TODAY),
                new CompletionDate(2L, TODAY)));

        Map<Long, List<LocalDate>> result = reminderService.getRecentCompletedDates(List.of(vitamins, bath));

        assertEquals(Map.of(1L, List.of(TODAY.minusDays(1), TODAY), 2L, List.of(TODAY)), result);
        verify(completionRepository, times(1)).findDates(any(), any(), any());
    }

    @Test
    void shouldNotQueryCompletedDatesForAnEmptyList() {
        assertEquals(Map.of(), reminderService.getRecentCompletedDates(List.of()));
        verify(completionRepository, never()).findDates(any(), any(), any());
    }

    private Reminder reminder(RepeatPattern repeat) {
        Reminder reminder = new Reminder();
        reminder.setId(1L);
        reminder.setTitle("Vitamin D");
        reminder.setTime(TODAY.atTime(8, 0));
        reminder.setRepeat(repeat);
        return reminder;
    }
}
