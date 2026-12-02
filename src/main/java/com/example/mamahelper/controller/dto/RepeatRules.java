package com.example.mamahelper.controller.dto;

import com.example.mamahelper.entity.RepeatPattern;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

// Checks shared by the create and update requests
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
}
