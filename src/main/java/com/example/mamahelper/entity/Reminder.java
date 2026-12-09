package com.example.mamahelper.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class Reminder {

    public static final int DEFAULT_NOTIFY_MINUTES_BEFORE = 10;
    public static final Set<Integer> NOTIFY_MINUTES_OPTIONS = Set.of(0, 5, 10, 15, 30, 60);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    private String title;

    @Size(max = 200)
    private String description;

    @NotNull
    private LocalDateTime time;

    private boolean notificationSent = false;

    @ManyToOne
    @JoinColumn(name = "child_id", nullable = false)
    private Child child;

    @Enumerated(EnumType.STRING)
    private RepeatPattern repeat = RepeatPattern.NONE;

    // EAGER because the scheduler reads days outside a web request
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> days = new HashSet<>();

    private LocalDate endDate;

    @ColumnDefault("10")
    @Column(nullable = false)
    private int notifyMinutesBefore = DEFAULT_NOTIFY_MINUTES_BEFORE;

    public boolean isNotificationSent() {
        return notificationSent;
    }

    public void setNotificationSent(boolean notificationSent) {
        this.notificationSent = notificationSent;
    }
}
