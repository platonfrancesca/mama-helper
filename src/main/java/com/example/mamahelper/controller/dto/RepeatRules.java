package com.example.mamahelper.controller.dto;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

final class RepeatRules {

    private RepeatRules() {
    }

    // Only weekly reminders have days
    static boolean daysMatchRepeat(RepeatPattern repeat, Set<DayOfWeek> days) {
        boolean hasDays = days != null && !days.isEmpty();
        return repeat == RepeatPattern.WEEKLY ? hasDays : !hasDays;
    }

    static boolean endDateNotBeforeTime(LocalDate endDate, LocalDateTime time) {
        return endDate == null || time == null || !endDate.isBefore(time.toLocalDate());
    }

    // Missing means the default; otherwise one of the offered options
    static boolean notifyMinutesValid(Integer notifyMinutesBefore) {
        return notifyMinutesBefore == null || Reminder.NOTIFY_MINUTES_OPTIONS.contains(notifyMinutesBefore);
    }

    static int notifyMinutesOrDefault(Integer notifyMinutesBefore) {
        return notifyMinutesBefore == null ? Reminder.DEFAULT_NOTIFY_MINUTES_BEFORE : notifyMinutesBefore;
    }
}
