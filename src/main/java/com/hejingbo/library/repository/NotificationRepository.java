package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {

    List<Notification> findTop30ByUserIdOrderByCreateTimeDesc(String userId);

    long countByUserIdAndReadFlagFalse(String userId);

    List<Notification> findByUserIdAndReadFlagFalse(String userId);

    void deleteByUserId(String userId);
}
