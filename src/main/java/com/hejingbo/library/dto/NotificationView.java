package com.hejingbo.library.dto;

import com.hejingbo.library.entity.Notification;

import java.time.LocalDateTime;

public record NotificationView(
        String id,
        String title,
        String content,
        String type,
        String link,
        boolean read,
        LocalDateTime createTime
) {

    public static NotificationView from(Notification notification) {
        return new NotificationView(
                notification.getId(),
                notification.getTitle(),
                notification.getContent(),
                notification.getType(),
                notification.getLink(),
                notification.isRead(),
                notification.getCreateTime()
        );
    }
}
