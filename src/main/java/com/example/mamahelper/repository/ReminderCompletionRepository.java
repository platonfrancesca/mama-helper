package com.example.mamahelper.repository;

import com.example.mamahelper.entity.ReminderCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ReminderCompletionRepository extends JpaRepository<ReminderCompletion, Long> {

    // One query for many reminders (avoids N+1)
    @Query("""
            select new com.example.mamahelper.repository.CompletionDate(c.reminder.id, c.date)
            from ReminderCompletion c
            where c.reminder.id in :reminderIds and c.date between :from and :to
            order by c.date
            """)
    List<CompletionDate> findDates(Collection<Long> reminderIds, LocalDate from, LocalDate to);

    boolean existsByReminderIdAndDate(Long reminderId, LocalDate date);

    void deleteByReminderIdAndDate(Long reminderId, LocalDate date);

    void deleteByReminderId(Long reminderId);

    void deleteByReminderChildId(Long childId);
}
