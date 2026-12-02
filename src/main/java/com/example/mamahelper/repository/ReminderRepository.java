package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    void deleteByChildId(Long childId);

    List<Reminder> findAllByOrderByTimeAsc();

    List<Reminder> findByChildIdOrderByTimeAsc(Long childId);

    List<Reminder> findByNotificationSentFalseAndTimeAfterAndTimeLessThanEqual(LocalDateTime from, LocalDateTime to);

    List<Reminder> findByNotificationSentFalseAndRepeatNotAndTimeLessThanEqual(RepeatPattern repeat, LocalDateTime now);
}
