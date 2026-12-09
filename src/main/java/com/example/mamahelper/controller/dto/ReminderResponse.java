package com.example.mamahelper.controller.dto;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// time is the next occurrence
public record ReminderResponse(
        Long id,
        String title,
        String description,
        LocalDateTime time,
        boolean notificationSent,
        ChildResponse child,
        RepeatPattern repeat,
        List<DayOfWeek> days,
        LocalDate endDate,
        int notifyMinutesBefore,
        // Days marked as done, from 7 days ago to today
        List<LocalDate> completedDates
) {
    public static ReminderResponse from(Reminder reminder, List<LocalDate> completedDates) {
        return new ReminderResponse(
                reminder.getId(),
                reminder.getTitle(),
                reminder.getDescription(),
                reminder.getTime(),
                reminder.isNotificationSent(),
                reminder.getChild() == null ? null : ChildResponse.from(reminder.getChild()),
                reminder.getRepeat(),
                reminder.getDays() == null ? List.of() : reminder.getDays().stream().sorted().toList(),
                reminder.getEndDate(),
                reminder.getNotifyMinutesBefore(),
                completedDates);
    }
}
