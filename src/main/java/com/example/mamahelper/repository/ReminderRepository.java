package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    void deleteByChildId(Long childId);

    // The list queries join days and child into the same SQL query to avoid the N+1 problem.
    // The @EntityGraph annotation tells Spring Data JPA to fetch the specified relationships eagerly.
    @EntityGraph(attributePaths = {"days", "child"})
    List<Reminder> findAllByOrderByTimeAsc();

    @EntityGraph(attributePaths = {"days", "child"})
    List<Reminder> findByChildIdOrderByTimeAsc(Long childId);

    @EntityGraph(attributePaths = {"days", "child"})
    List<Reminder> findByNotificationSentFalseAndTimeAfterAndTimeLessThanEqual(LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"days", "child"})
    List<Reminder> findByNotificationSentFalseAndRepeatNotAndTimeLessThanEqual(RepeatPattern repeat, LocalDateTime now);
}
