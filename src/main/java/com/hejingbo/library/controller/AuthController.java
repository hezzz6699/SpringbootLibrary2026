package com.hejingbo.library.controller;

import com.hejingbo.library.aop.LogOperation;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.dto.LoginRequest;
import com.hejingbo.library.dto.LoginResponse;
import com.hejingbo.library.dto.RegisterRequest;
import com.hejingbo.library.dto.UserView;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @LogOperation("登录")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest,
                                            HttpServletRequest request) {
        LoginResponse result = authService.login(loginRequest);
        // 登录接口在拦截器白名单中，AOP 取不到登录后的用户上下文，这里显式提供操作人。
        request.setAttribute("logUserName", result.user().name());
        return ApiResponse.ok("登录成功", result);
    }

    @PostMapping("/register")
    @LogOperation("注册")
    public ApiResponse<UserView> register(@Valid @RequestBody RegisterRequest registerRequest,
                                          HttpServletRequest request) {
        UserView user = authService.register(registerRequest);
        request.setAttribute("logUserName", user.name());
        return ApiResponse.ok("注册成功", user);
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me() {
        return ApiResponse.ok(UserView.from(AuthContext.get()));
    }

    @PostMapping("/logout")
    @LogOperation("退出登录")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
