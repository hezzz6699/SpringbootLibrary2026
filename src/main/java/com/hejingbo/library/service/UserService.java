package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.PasswordChangeRequest;
import com.hejingbo.library.dto.ProfileUpdateRequest;
import com.hejingbo.library.dto.UserUpsertRequest;
import com.hejingbo.library.dto.UserView;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.LoanRepository;
import com.hejingbo.library.repository.NotificationRepository;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.repository.UserRepository;
import com.hejingbo.library.repository.UserSpecifications;
import com.hejingbo.library.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Set<String> ROLES = Set.of("ADMIN", "OPERATOR", "STUDENT", "TEACHER");

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserFactory userFactory;

    @Transactional(readOnly = true)
    public PageResult<UserView> search(String keyword, String role, Boolean enabled, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<User> result = userRepository.findAll(
                UserSpecifications.filter(keyword, role, enabled),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createTime"))
        );
        return PageResult.of(result.map(UserView::from));
    }

    @Transactional(readOnly = true)
    public UserView get(String id) {
        return UserView.from(requireUser(id));
    }

    @Transactional
    public UserView create(UserUpsertRequest request) {
        String role = userFactory.normalizeRole(request.role());
        if (!ROLES.contains(role)) {
            throw BusinessException.badRequest("不支持的用户角色");
        }
        String phone = request.phone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw BusinessException.badRequest("该手机号已存在");
        }
        if (!StringUtils.hasText(request.password())) {
            throw BusinessException.badRequest("新增用户必须设置初始密码");
        }

        User user = userFactory.create(role);
        user.setName(request.name().trim());
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setEnabled(request.enabled() == null || request.enabled());
        userFactory.applyRoleFields(user, request.major(), request.grade(), request.college(),
                request.title(), request.area(), request.duty(),
                request.permissionLevel(), request.entryTime());
        userRepository.save(user);
        return UserView.from(user);
    }

    @Transactional
    public UserView update(String id, UserUpsertRequest request) {
        User user = requireUser(id);
        String role = userFactory.normalizeRole(request.role());
        if (!role.equals(user.getRole())) {
            throw BusinessException.badRequest("用户角色创建后不可修改；如需调整请停用后重新创建");
        }
        String phone = request.phone().trim();
        if (userRepository.existsByPhoneAndIdNot(phone, id)) {
            throw BusinessException.badRequest("该手机号已被其他用户使用");
        }

        user.setName(request.name().trim());
        user.setPhone(phone);
        if (StringUtils.hasText(request.password())) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        if (request.enabled() != null) {
            if (id.equals(AuthContext.get().getId()) && !request.enabled()) {
                throw BusinessException.badRequest("不能停用当前登录账号");
            }
            user.setEnabled(request.enabled());
        }
        userFactory.applyRoleFields(user, request.major(), request.grade(), request.college(),
                request.title(), request.area(), request.duty(),
                request.permissionLevel(), request.entryTime());
        userRepository.save(user);
        return UserView.from(user);
    }

    @Transactional
    public UserView updateProfile(ProfileUpdateRequest request) {
        User current = AuthContext.get();
        User user = requireUser(current.getId());
        String phone = request.phone().trim();
        if (userRepository.existsByPhoneAndIdNot(phone, user.getId())) {
            throw BusinessException.badRequest("该手机号已被其他用户使用");
        }
        user.setName(request.name().trim());
        user.setPhone(phone);
        userFactory.applyProfileFields(user, request.major(), request.grade(), request.college(),
                request.title(), request.area(), request.duty());
        userRepository.save(user);
        return UserView.from(user);
    }

    @Transactional
    public void changePassword(PasswordChangeRequest request) {
        User current = AuthContext.get();
        User user = requireUser(current.getId());
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void delete(String id) {
        User current = AuthContext.get();
        if (current.getId().equals(id)) {
            throw BusinessException.badRequest("不能删除当前登录账号");
        }
        User user = requireUser(id);
        if ("ADMIN".equals(user.getRole()) && userRepository.countByRole("ADMIN") <= 1) {
            throw BusinessException.badRequest("系统至少需要保留一个管理员账号");
        }
        if (loanRepository.existsByUserId(id)) {
            throw BusinessException.badRequest("该用户存在借阅记录，不能删除；可以停用账号");
        }
        if (reservationRepository.existsByUserId(id)) {
            throw BusinessException.badRequest("该用户存在预约记录，不能删除；可以停用账号");
        }
        notificationRepository.deleteByUserId(id);
        userRepository.delete(user);
    }

    @Transactional
    public UserView toggleEnabled(String id, boolean enabled) {
        User current = AuthContext.get();
        if (current.getId().equals(id) && !enabled) {
            throw BusinessException.badRequest("不能停用当前登录账号");
        }
        User user = requireUser(id);
        if ("ADMIN".equals(user.getRole()) && !enabled && userRepository.countByRole("ADMIN") <= 1) {
            throw BusinessException.badRequest("系统至少需要保留一个启用状态的管理员");
        }
        user.setEnabled(enabled);
        userRepository.save(user);
        return UserView.from(user);
    }

    @Transactional(readOnly = true)
    public User requireUser(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
    }
}
