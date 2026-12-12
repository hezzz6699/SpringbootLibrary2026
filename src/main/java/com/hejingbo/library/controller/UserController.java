package com.hejingbo.library.controller;

import com.hejingbo.library.aop.LogOperation;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.PasswordChangeRequest;
import com.hejingbo.library.dto.ProfileUpdateRequest;
import com.hejingbo.library.dto.UserUpsertRequest;
import com.hejingbo.library.dto.UserView;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<PageResult<UserView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AuthContext.requireStaff();
        return ApiResponse.ok(userService.search(keyword, role, enabled, page, size));
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me() {
        return ApiResponse.ok(UserView.from(AuthContext.get()));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserView> detail(@PathVariable String id) {
        AuthContext.requireStaff();
        return ApiResponse.ok(userService.get(id));
    }

    @PutMapping("/me")
    @LogOperation("修改个人资料")
    public ApiResponse<UserView> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.ok("资料已更新", userService.updateProfile(request));
    }

    @PutMapping("/me/password")
    @LogOperation("修改密码")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(request);
        return ApiResponse.ok();
    }

    @PostMapping
    @LogOperation("新增用户")
    public ApiResponse<UserView> create(@Valid @RequestBody UserUpsertRequest request) {
        AuthContext.requireAdmin();
        return ApiResponse.ok("用户已新增", userService.create(request));
    }

    @PutMapping("/{id}")
    @LogOperation("编辑用户")
    public ApiResponse<UserView> update(@PathVariable String id, @Valid @RequestBody UserUpsertRequest request) {
        AuthContext.requireAdmin();
        return ApiResponse.ok("用户已更新", userService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @LogOperation("启用或停用用户")
    public ApiResponse<UserView> toggle(@PathVariable String id, @RequestParam boolean enabled) {
        AuthContext.requireAdmin();
        return ApiResponse.ok(enabled ? "账号已启用" : "账号已停用", userService.toggleEnabled(id, enabled));
    }

    @DeleteMapping("/{id}")
    @LogOperation("删除用户")
    public ApiResponse<Void> delete(@PathVariable String id) {
        AuthContext.requireAdmin();
        userService.delete(id);
        return ApiResponse.ok();
    }
}
