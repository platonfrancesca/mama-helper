package com.example.mamahelper.controller;

import com.example.mamahelper.controller.dto.CreateReminderRequest;
import com.example.mamahelper.controller.dto.ReminderResponse;
import com.example.mamahelper.controller.dto.UpdateReminderRequest;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping
    public ReminderResponse createReminder(@Valid @RequestBody CreateReminderRequest request) {
        return toResponse(reminderService.createReminder(request.toEntity(), request.getChildId()));
    }

    @GetMapping
    public List<ReminderResponse> getReminders(@RequestParam(required = false) Long childId) {
        return toResponses(reminderService.getReminders(childId));
    }

    @GetMapping("/{reminderId}")
    public ResponseEntity<ReminderResponse> getReminderById(@PathVariable Long reminderId) {
        return ResponseEntity.ok(toResponse(reminderService.getReminderById(reminderId)));
    }

    @PutMapping("/{reminderId}")
    public ResponseEntity<ReminderResponse> updateReminder(@PathVariable Long reminderId,
                                                           @Valid @RequestBody UpdateReminderRequest request) {
        return ResponseEntity.ok(toResponse(reminderService.updateReminder(reminderId, request.toEntity())));
    }

    @DeleteMapping("/{reminderId}")
    public ResponseEntity<Void> deleteReminder(@PathVariable Long reminderId) {
        reminderService.deleteReminder(reminderId);

        return ResponseEntity.noContent().build();
    }

    // PUT: the URL names one resource, and repeating the call changes nothing
    @PutMapping("/{reminderId}/completions/{date}")
    public ResponseEntity<Void> markDone(@PathVariable Long reminderId,
                                         @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        reminderService.markDone(reminderId, date);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{reminderId}/completions/{date}")
    public ResponseEntity<Void> unmarkDone(@PathVariable Long reminderId,
                                           @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        reminderService.unmarkDone(reminderId, date);

        return ResponseEntity.noContent().build();
    }

    private ReminderResponse toResponse(Reminder reminder) {
        return toResponses(List.of(reminder)).getFirst();
    }

    // Completed dates for all reminders in one query
    private List<ReminderResponse> toResponses(List<Reminder> reminders) {
        Map<Long, List<LocalDate>> completedDates = reminderService.getRecentCompletedDates(reminders);
        return reminders.stream()
                .map(r -> ReminderResponse.from(r, completedDates.getOrDefault(r.getId(), List.of())))
                .toList();
    }
}
