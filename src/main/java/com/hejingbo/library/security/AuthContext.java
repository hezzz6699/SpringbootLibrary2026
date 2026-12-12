package com.hejingbo.library.security;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.entity.User;

/**
 * 当前请求用户上下文，由登录拦截器写入，请求结束后清理。
 */
public final class AuthContext {

    private static final ThreadLocal<User> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(User user) {
        HOLDER.set(user);
    }

    public static User get() {
        User user = HOLDER.get();
        if (user == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        return user;
    }

    public static User getOrNull() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static boolean isStaff() {
        User user = getOrNull();
        return user != null && ("ADMIN".equals(user.getRole()) || "OPERATOR".equals(user.getRole()));
    }

    public static boolean isAdmin() {
        User user = getOrNull();
        return user != null && "ADMIN".equals(user.getRole());
    }

    public static void requireStaff() {
        if (!isStaff()) {
            throw BusinessException.forbidden("只有管理员或图书管理员可以执行该操作");
        }
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw BusinessException.forbidden("只有系统管理员可以执行该操作");
        }
    }
}
