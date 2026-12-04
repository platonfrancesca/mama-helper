package com.example.mamahelper.service;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public final class NextOccurrenceCalculator {

    private NextOccurrenceCalculator() {
    }

    // Empty when the reminder doesn't repeat or is past its end date
    public static Optional<LocalDateTime> nextOccurrenceAfter(Reminder reminder, LocalDateTime after) {
        LocalTime timeOfDay = reminder.getTime().toLocalTime();

        // Every daily or weekly reminder occurs within 8 days
        for (int i = 0; i <= 7; i++) {
            LocalDateTime candidate = after.toLocalDate().plusDays(i).atTime(timeOfDay);

            if (candidate.isAfter(after) && occursOn(reminder, candidate.toLocalDate())) {
                return isOnOrBeforeEndDate(reminder, candidate) ? Optional.of(candidate) : Optional.empty();
            }
        }
        return Optional.empty(); // NONE, or WEEKLY with no days
    }

    // One-time: only its own day. Repeating: its pattern's days up to the end date.
    public static boolean occursOnDate(Reminder reminder, LocalDate day) {
        boolean oneTime = reminder.getRepeat() == null || reminder.getRepeat() == RepeatPattern.NONE;
        if (oneTime) {
            return reminder.getTime().toLocalDate().equals(day);
        }
        return occursOn(reminder, day)
                && (reminder.getEndDate() == null || !day.isAfter(reminder.getEndDate()));
    }

    public static Optional<LocalDateTime> firstOccurrenceFrom(Reminder reminder, LocalDateTime start) {
        boolean oneTime = reminder.getRepeat() == null || reminder.getRepeat() == RepeatPattern.NONE;
        if (oneTime || occursOn(reminder, start.toLocalDate())) {
            return Optional.of(start);
        }
        return nextOccurrenceAfter(reminder, start);
    }

    private static boolean occursOn(Reminder reminder, LocalDate day) {
        if (reminder.getRepeat() == null) {
            return false; // old rows from before repeat existed
        }
        return switch (reminder.getRepeat()) {
            case NONE -> false;
            case DAILY -> true;
            case WEEKLY -> reminder.getDays().contains(day.getDayOfWeek());
        };
    }

    private static boolean isOnOrBeforeEndDate(Reminder reminder, LocalDateTime occurrence) {
        return reminder.getEndDate() == null || !occurrence.toLocalDate().isAfter(reminder.getEndDate());
    }
}
