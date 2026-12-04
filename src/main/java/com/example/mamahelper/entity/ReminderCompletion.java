package com.example.mamahelper.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

// One occurrence marked as done (see ADR 0002)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "reminder_completions",
        // At most one row per reminder and day
        uniqueConstraints = @UniqueConstraint(columnNames = {"reminder_id", "date"})
)
public class ReminderCompletion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reminder_id", nullable = false)
    private Reminder reminder;

    // Day of the occurrence (completedAt is when it was ticked)
    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, updatable = false)
    private LocalDateTime completedAt;
}
