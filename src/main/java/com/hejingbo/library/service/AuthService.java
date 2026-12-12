package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.dto.LoginRequest;
import com.hejingbo.library.dto.LoginResponse;
import com.hejingbo.library.dto.RegisterRequest;
import com.hejingbo.library.dto.UserView;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.UserRepository;
import com.hejingbo.library.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Set<String> REGISTER_ROLES = Set.of("STUDENT", "TEACHER");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final UserFactory userFactory;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String phone = request.phone() == null ? "" : request.phone().trim();
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> BusinessException.unauthorized("手机号或密码错误"));
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw BusinessException.forbidden("账号已被停用，请联系管理员");
        }
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw BusinessException.unauthorized("手机号或密码错误");
        }
        user.setLoginTime(LocalDateTime.now());
        userRepository.save(user);
        return new LoginResponse(tokenService.create(user), UserView.from(user));
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        String role = userFactory.normalizeRole(request.role());
        if (!REGISTER_ROLES.contains(role)) {
            throw BusinessException.badRequest("注册仅支持学生或教师角色");
        }
        String phone = request.phone() == null ? "" : request.phone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw BusinessException.badRequest("该手机号已被注册");
        }
        if (!StringUtils.hasText(request.password()) || request.password().length() < 6) {
            throw BusinessException.badRequest("密码长度至少 6 位");
        }

        User user = userFactory.create(role);
        user.setName(request.name().trim());
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setEnabled(true);
        userFactory.applyRoleFields(user, request.major(), request.grade(), request.college(),
                request.title(), null, null, null, null);
        userRepository.save(user);
        return UserView.from(user);
    }
}
