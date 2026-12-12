package com.hejingbo.library.controller;

import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.dto.NotificationView;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.UserRepository;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.security.TokenService;
import com.hejingbo.library.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final TokenService tokenService;
    private final UserRepository userRepository;

    @GetMapping
    public ApiResponse<List<NotificationView>> list() {
        return ApiResponse.ok(notificationService.list(AuthContext.get().getId()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", notificationService.unreadCount(AuthContext.get().getId())));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable String id) {
        notificationService.markRead(AuthContext.get().getId(), id);
        return ApiResponse.ok();
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> markAllRead() {
        notificationService.markAllRead(AuthContext.get().getId());
        return ApiResponse.ok();
    }

    /**
     * SSE 实时消息流。EventSource 无法设置 Authorization 头，所以 token 通过 query 参数传递。
     */
    @GetMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter stream(@RequestParam("token") String token) {
        TokenService.TokenClaims claims = tokenService.parse(token);
        User user = userRepository.findById(claims.userId())
                .orElseThrow(() -> BusinessException.unauthorized("用户不存在"));
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw BusinessException.unauthorized("账号已被停用");
        }
        return notificationService.stream(user.getId());
    }
}
