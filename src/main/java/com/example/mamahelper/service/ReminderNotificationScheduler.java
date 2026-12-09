package com.example.mamahelper.service;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;
import com.example.mamahelper.repository.ReminderRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class ReminderNotificationScheduler {

    // The largest notifyMinutesBefore option: the query must look this far ahead
    static final int MAX_NOTIFY_MINUTES = 60;
    // Runs once a minute, so an "at time" reminder may first be seen up to a
    // minute after its time: look back that far so it still gets its notification
    static final int RUN_INTERVAL_MINUTES = 1;

    private final ReminderRepository reminderRepository;
    private final Clock clock;
    private final NotificationService notificationService;

    public ReminderNotificationScheduler(ReminderRepository reminderRepository,
                                         Clock clock,
                                         NotificationService notificationService) {
        this.reminderRepository = reminderRepository;
        this.clock = clock;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedRate = 60000)
    public void checkReminders() {
        LocalDateTime now = LocalDateTime.now(clock);

        // Notify first: an "at time" reminder that has just passed must be sent
        // before skipMissedOccurrences rolls it forward without a notification
        List<Reminder> candidates = reminderRepository.findByNotificationSentFalseAndTimeAfterAndTimeLessThanEqual(
                now.minusMinutes(RUN_INTERVAL_MINUTES), now.plusMinutes(MAX_NOTIFY_MINUTES));

        // Each reminder has its own notify time, so the window is filtered here
        for (Reminder reminder : candidates) {
            if (isTimeToNotify(reminder, now)) {
                sendNotification(reminder);
            }
        }

        skipMissedOccurrences(now);
    }

    private boolean isTimeToNotify(Reminder reminder, LocalDateTime now) {
        LocalDateTime notifyAt = reminder.getTime().minusMinutes(reminder.getNotifyMinutesBefore());
        return !notifyAt.isAfter(now);
    }

    // A late reminder is just noise, so missed occurrences are skipped silently
    private void skipMissedOccurrences(LocalDateTime now) {
        List<Reminder> missedReminders = reminderRepository
                .findByNotificationSentFalseAndRepeatNotAndTimeLessThanEqual(RepeatPattern.NONE, now);

        for (Reminder reminder : missedReminders) {
            rollForwardOrFinish(reminder, now);
            reminderRepository.save(reminder);
        }
    }

    private void sendNotification(Reminder reminder) {
        notificationService.createNotification(reminder);

        rollForwardOrFinish(reminder, reminder.getTime());
        reminderRepository.save(reminder);
    }

    private void rollForwardOrFinish(Reminder reminder, LocalDateTime after) {
        Optional<LocalDateTime> next = NextOccurrenceCalculator.nextOccurrenceAfter(reminder, after);

        if (next.isPresent()) {
            reminder.setTime(next.get());
            reminder.setNotificationSent(false);
        } else {
            reminder.setNotificationSent(true);
        }
    }
}
