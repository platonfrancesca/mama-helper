package com.example.mamahelper.repository;

import com.example.mamahelper.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    void deleteByReminderId(Long reminderId);

    void deleteByReminderChildId(Long childId);

    // A null parameter means "don't filter on it"
    @Query("""
            select n from Notification n
            where (:childId is null or n.reminder.child.id = :childId)
              and (:read is null or n.read = :read)
            order by n.createdAt desc
            """)
    List<Notification> findFiltered(Long childId, Boolean read);

    @Query("""
            select count(n) from Notification n
            where n.read = false
              and (:childId is null or n.reminder.child.id = :childId)
            """)
    long countUnread(Long childId);
}
