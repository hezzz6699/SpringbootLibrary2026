package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.dto.NotificationView;
import com.hejingbo.library.entity.Notification;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 站内消息与 SSE 实时推送。预约到书、逾期提醒会立即推送到浏览器。
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final long SSE_TIMEOUT = 30L * 60 * 1000;

    private final NotificationRepository notificationRepository;
    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    @Transactional
    public NotificationView create(User user, String title, String content, String type, String link) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setLink(link);
        notification.setReadFlag(false);
        notificationRepository.save(notification);
        NotificationView view = NotificationView.from(notification);
        push(user.getId(), view);
        return view;
    }

    public SseEmitter stream(String userId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        emitters.computeIfAbsent(userId, key -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable remove = () -> removeEmitter(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("unread", unreadCount(userId)), MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            remove.run();
        }
        return emitter;
    }

    @Transactional(readOnly = true)
    public List<NotificationView> list(String userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreateTimeDesc(userId)
                .stream()
                .map(NotificationView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadFlagFalse(userId);
    }

    @Transactional
    public void markRead(String userId, String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("消息不存在"));
        if (!notification.getUser().getId().equals(userId)) {
            throw BusinessException.forbidden("无权操作该消息");
        }
        if (!notification.isRead()) {
            notification.setReadFlag(true);
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllRead(String userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFlagFalse(userId);
        unread.forEach(notification -> notification.setReadFlag(true));
        notificationRepository.saveAll(unread);
    }

    private void push(String userId, NotificationView view) {
        List<SseEmitter> userEmitters = emitters.get(userId);
        if (userEmitters == null || userEmitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : userEmitters) {
            try {
                emitter.send(SseEmitter.event().name("notification").data(view, MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                removeEmitter(userId, emitter);
            }
        }
    }

    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        emitters.forEach((userId, list) -> {
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (Exception e) {
                    removeEmitter(userId, emitter);
                }
            }
        });
    }

    private void removeEmitter(String userId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(userId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emitters.remove(userId);
            }
        }
        try {
            emitter.complete();
        } catch (Exception ignored) {
            // 已关闭的连接无需处理
        }
        log.debug("SSE connection removed for user {}", userId);
    }
}
