package com.example.mamahelper.controller.dto;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Data
public class CreateReminderRequest {

    @NotBlank
    @Size(max = 100)
    private String title;

    @Size(max = 200)
    private String description;

    @NotNull
    private LocalDateTime time;

    @NotNull
    private Long childId;

    // Optional: missing means NONE
    private RepeatPattern repeat;

    private Set<DayOfWeek> days;

    private LocalDate endDate;

    // Optional: missing means 10 minutes before
    private Integer notifyMinutesBefore;

    @AssertTrue(message = "weekly reminders need at least one day, other reminders must have no days")
    public boolean isDaysMatchRepeat() {
        return RepeatRules.daysMatchRepeat(repeatOrNone(), days);
    }

    @AssertTrue(message = "must not be before the first occurrence")
    public boolean isEndDateValid() {
        return RepeatRules.endDateNotBeforeTime(endDate, time);
    }

    @AssertTrue(message = "must be one of 0, 5, 10, 15, 30 or 60 minutes")
    public boolean isNotifyMinutesBeforeValid() {
        return RepeatRules.notifyMinutesValid(notifyMinutesBefore);
    }

    public Reminder toEntity() {
        Reminder reminder = new Reminder();
        reminder.setTitle(title);
        reminder.setDescription(description);
        reminder.setTime(time);
        reminder.setRepeat(repeatOrNone());
        reminder.setDays(days == null ? new HashSet<>() : new HashSet<>(days));
        reminder.setEndDate(endDate);
        reminder.setNotifyMinutesBefore(RepeatRules.notifyMinutesOrDefault(notifyMinutesBefore));
        return reminder;
    }

    private RepeatPattern repeatOrNone() {
        return repeat == null ? RepeatPattern.NONE : repeat;
    }
}
