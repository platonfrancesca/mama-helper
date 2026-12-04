package com.example.mamahelper.service;

import com.example.mamahelper.controller.exceptions.InvalidRequestException;
import com.example.mamahelper.controller.exceptions.ResourceNotFoundException;
import com.example.mamahelper.entity.Child;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.ReminderCompletion;
import com.example.mamahelper.repository.CompletionDate;
import com.example.mamahelper.repository.ChildRepository;
import com.example.mamahelper.repository.NotificationRepository;
import com.example.mamahelper.repository.ReminderCompletionRepository;
import com.example.mamahelper.repository.ReminderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final ChildRepository childRepository;
    private final NotificationRepository notificationRepository;
    private final ReminderCompletionRepository completionRepository;
    private final Clock clock;

    public ReminderService(ReminderRepository reminderRepository,
                           ChildRepository childRepository,
                           NotificationRepository notificationRepository,
                           ReminderCompletionRepository completionRepository,
                           Clock clock) {
        this.reminderRepository = reminderRepository;
        this.childRepository = childRepository;
        this.notificationRepository = notificationRepository;
        this.completionRepository = completionRepository;
        this.clock = clock;
    }

    public Reminder createReminder(Reminder reminder, Long childId) {
        Child child = childRepository.findById(childId)
                .orElseThrow(() -> new ResourceNotFoundException("Child not found with id: " + childId));
        reminder.setChild(child);
        moveToFirstOccurrence(reminder);

        return reminderRepository.save(reminder);
    }

    public List<Reminder> getReminders(Long childId) {
        if (childId == null) {
            return reminderRepository.findAllByOrderByTimeAsc();
        }
        if (!childRepository.existsById(childId)) {
            throw new ResourceNotFoundException("Child not found with id: " + childId);
        }
        return reminderRepository.findByChildIdOrderByTimeAsc(childId);
    }

    public Reminder getReminderById(Long id) {
        return reminderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found with id: " + id));
    }

    public Reminder updateReminder(Long id, Reminder updatedReminder) {
        return reminderRepository.findById(id)
                .map(reminder -> {
                    reminder.setTitle(updatedReminder.getTitle());
                    reminder.setDescription(updatedReminder.getDescription());

                    boolean scheduleChanged = !reminder.getTime().equals(updatedReminder.getTime())
                            || reminder.getRepeat() != updatedReminder.getRepeat()
                            || !Objects.equals(reminder.getDays(), updatedReminder.getDays())
                            || !Objects.equals(reminder.getEndDate(), updatedReminder.getEndDate());

                    if (scheduleChanged) {
                        reminder.setTime(updatedReminder.getTime());
                        reminder.setRepeat(updatedReminder.getRepeat());
                        reminder.setDays(new HashSet<>(updatedReminder.getDays()));
                        reminder.setEndDate(updatedReminder.getEndDate());
                        reminder.setNotificationSent(false);
                        moveToFirstOccurrence(reminder);
                    }

                    return reminderRepository.save(reminder);
                })
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found with id: " + id));
    }

    // A weekly reminder must land on one of its chosen days
    private void moveToFirstOccurrence(Reminder reminder) {
        NextOccurrenceCalculator.firstOccurrenceFrom(reminder, reminder.getTime())
                .ifPresent(reminder::setTime);
    }

    @Transactional
    public void deleteReminder(Long id) {
        if (!reminderRepository.existsById(id)) {
            throw new ResourceNotFoundException("Reminder not found with id: " + id);
        }
        notificationRepository.deleteByReminderId(id);
        completionRepository.deleteByReminderId(id);
        reminderRepository.deleteById(id);
    }

    static final int COMPLETED_DATES_DAYS = 7;

    // Completed dates per reminder id, from COMPLETED_DATES_DAYS ago to today
    public Map<Long, List<LocalDate>> getRecentCompletedDates(List<Reminder> reminders) {
        if (reminders.isEmpty()) {
            return Map.of();
        }
        LocalDate today = LocalDate.now(clock);
        List<Long> ids = reminders.stream().map(Reminder::getId).toList();

        return completionRepository.findDates(ids, today.minusDays(COMPLETED_DATES_DAYS), today).stream()
                .collect(Collectors.groupingBy(CompletionDate::reminderId,
                        Collectors.mapping(CompletionDate::date, Collectors.toList())));
    }

    // Idempotent: marking a done day again changes nothing
    public void markDone(Long id, LocalDate date) {
        Reminder reminder = getReminderById(id);

        if (date.isAfter(LocalDate.now(clock))) {
            throw new InvalidRequestException("Can't mark a reminder as done for a future date: " + date);
        }
        if (!NextOccurrenceCalculator.occursOnDate(reminder, date)) {
            throw new InvalidRequestException("Reminder " + id + " doesn't occur on " + date);
        }
        if (completionRepository.existsByReminderIdAndDate(id, date)) {
            return;
        }
        completionRepository.save(new ReminderCompletion(null, reminder, date, LocalDateTime.now(clock)));
    }

    // Idempotent: undoing a day that isn't done changes nothing
    @Transactional
    public void unmarkDone(Long id, LocalDate date) {
        getReminderById(id);
        completionRepository.deleteByReminderIdAndDate(id, date);
    }
}
