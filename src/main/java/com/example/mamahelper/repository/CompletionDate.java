package com.example.mamahelper.repository;

import java.time.LocalDate;

// Query result: just the reminder id and the date
public record CompletionDate(Long reminderId, LocalDate date) {
}
