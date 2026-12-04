package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Child;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.RepeatPattern;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Guards against the N+1 problem: loading a list of reminders must not run
 * an extra query per reminder (for its days) or per child.
 */
@SpringBootTest
@Transactional
class ReminderQueryCountTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Autowired
    private ReminderRepository reminderRepository;

    @Autowired
    private ChildRepository childRepository;

    @Autowired
    private ReminderCompletionRepository completionRepository;

    @Autowired
    private EntityManager entityManager;

    private Statistics statistics;
    private Child maria;

    @BeforeEach
    void setUp() {
        statistics = entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class)
                .getStatistics();

        maria = childRepository.save(new Child(null, "Maria", LocalDate.of(2026, 1, 1)));
        Child luca = childRepository.save(new Child(null, "Luca", LocalDate.of(2024, 5, 17)));

        // Several days on one reminder: a join could repeat it once per day
        save("Swimming", maria, NOW.plusMinutes(5), RepeatPattern.WEEKLY,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));
        save("Vitamin D", maria, NOW.plusMinutes(8), RepeatPattern.DAILY, Set.of());
        save("Doctor", luca, NOW.plusMinutes(9), RepeatPattern.NONE, Set.of());

        // Write everything, then forget it: otherwise Hibernate would answer
        // from its memory (the persistence context) and run no queries at all
        entityManager.flush();
        entityManager.clear();
        statistics.clear();
    }

    @Test
    void findAllByOrderByTimeAscUsesOneQuery() {
        List<Reminder> reminders = reminderRepository.findAllByOrderByTimeAsc();
        touchDaysAndChild(reminders);

        assertEquals(List.of("Swimming", "Vitamin D", "Doctor"), titles(reminders));
        assertEquals(3, reminders.getFirst().getDays().size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    void findByChildIdOrderByTimeAscUsesOneQuery() {
        List<Reminder> reminders = reminderRepository.findByChildIdOrderByTimeAsc(maria.getId());
        touchDaysAndChild(reminders);

        assertEquals(List.of("Swimming", "Vitamin D"), titles(reminders));
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    void schedulerDueQueryUsesOneQuery() {
        List<Reminder> reminders = reminderRepository
                .findByNotificationSentFalseAndTimeAfterAndTimeLessThanEqual(NOW, NOW.plusMinutes(10));
        touchDaysAndChild(reminders);

        assertEquals(3, reminders.size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    void schedulerMissedQueryUsesOneQuery() {
        List<Reminder> reminders = reminderRepository
                .findByNotificationSentFalseAndRepeatNotAndTimeLessThanEqual(RepeatPattern.NONE, NOW.plusMinutes(10));
        touchDaysAndChild(reminders);

        assertEquals(List.of("Swimming", "Vitamin D"), titles(reminders));
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    void completedDatesForTheWholeListUseOneQuery() {
        List<Reminder> reminders = reminderRepository.findAllByOrderByTimeAsc();
        List<Long> ids = reminders.stream().map(Reminder::getId).toList();

        completionRepository.findDates(ids, NOW.toLocalDate().minusDays(7), NOW.toLocalDate());

        // Reminders + completions, not one query per reminder
        assertEquals(2, statistics.getPrepareStatementCount());
    }

    // Reads the fields the API returns, as the JSON serializer would
    private void touchDaysAndChild(List<Reminder> reminders) {
        reminders.forEach(r -> {
            r.getDays().size();
            r.getChild().getName();
        });
    }

    private List<String> titles(List<Reminder> reminders) {
        return reminders.stream().map(Reminder::getTitle).toList();
    }

    private void save(String title, Child child, LocalDateTime time, RepeatPattern repeat, Set<DayOfWeek> days) {
        Reminder reminder = new Reminder();
        reminder.setTitle(title);
        reminder.setChild(child);
        reminder.setTime(time);
        reminder.setRepeat(repeat);
        reminder.setDays(new java.util.HashSet<>(days));
        reminderRepository.save(reminder);
    }
}
