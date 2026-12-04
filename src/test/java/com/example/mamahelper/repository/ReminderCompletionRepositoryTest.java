package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Child;
import com.example.mamahelper.entity.Reminder;
import com.example.mamahelper.entity.ReminderCompletion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ReminderCompletionRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2030, 1, 1);

    @Autowired
    private ReminderCompletionRepository completionRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    @Autowired
    private ChildRepository childRepository;

    private Reminder vitamins;
    private Reminder bath;

    @BeforeEach
    void setUp() {
        Child maria = childRepository.save(new Child(null, "Maria", LocalDate.of(2026, 1, 1)));
        vitamins = saveReminder(maria, "Vitamin D");
        bath = saveReminder(maria, "Bath time");
    }

    @Test
    void shouldFindACompletionByReminderAndDate() {
        save(vitamins, TODAY);

        assertTrue(completionRepository.existsByReminderIdAndDate(vitamins.getId(), TODAY));
        assertFalse(completionRepository.existsByReminderIdAndDate(vitamins.getId(), TODAY.plusDays(1)));
        assertFalse(completionRepository.existsByReminderIdAndDate(bath.getId(), TODAY));
    }

    @Test
    void shouldRejectASecondCompletionForTheSameReminderAndDate() {
        save(vitamins, TODAY);

        // saveAndFlush runs the INSERT now, so the constraint is checked here
        assertThrows(DataIntegrityViolationException.class, () -> save(vitamins, TODAY));
    }

    @Test
    void shouldAllowTheSameDateForDifferentReminders() {
        save(vitamins, TODAY);
        save(bath, TODAY);

        assertEquals(2, completionRepository.count());
    }

    @Test
    void shouldDeleteOnlyTheGivenDate() {
        save(vitamins, TODAY);
        save(vitamins, TODAY.plusDays(1));

        completionRepository.deleteByReminderIdAndDate(vitamins.getId(), TODAY);

        assertFalse(completionRepository.existsByReminderIdAndDate(vitamins.getId(), TODAY));
        assertTrue(completionRepository.existsByReminderIdAndDate(vitamins.getId(), TODAY.plusDays(1)));
    }

    @Test
    void shouldFindDatesOfSeveralRemindersWithinTheWindow() {
        save(vitamins, TODAY.minusDays(8)); // too old
        save(vitamins, TODAY.minusDays(7));
        save(vitamins, TODAY);
        save(bath, TODAY.minusDays(1));

        List<CompletionDate> dates = completionRepository.findDates(
                List.of(vitamins.getId(), bath.getId()), TODAY.minusDays(7), TODAY);

        assertEquals(List.of(
                new CompletionDate(vitamins.getId(), TODAY.minusDays(7)),
                new CompletionDate(bath.getId(), TODAY.minusDays(1)),
                new CompletionDate(vitamins.getId(), TODAY)), dates);
    }

    private Reminder saveReminder(Child child, String title) {
        Reminder reminder = new Reminder();
        reminder.setTitle(title);
        reminder.setTime(TODAY.atTime(8, 0));
        reminder.setChild(child);
        return reminderRepository.save(reminder);
    }

    private ReminderCompletion save(Reminder reminder, LocalDate date) {
        return completionRepository.saveAndFlush(
                new ReminderCompletion(null, reminder, date, LocalDateTime.of(2030, 1, 1, 9, 0)));
    }
}
