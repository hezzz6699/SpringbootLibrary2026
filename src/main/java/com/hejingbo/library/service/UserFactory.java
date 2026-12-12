package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.entity.Admin;
import com.hejingbo.library.entity.Operator;
import com.hejingbo.library.entity.Student;
import com.hejingbo.library.entity.Teacher;
import com.hejingbo.library.entity.User;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 根据角色创建对应的 User 子类，并填充角色特有字段。
 */
@Component
public class UserFactory {

    public User create(String role) {
        return switch (normalizeRole(role)) {
            case "ADMIN" -> new Admin();
            case "OPERATOR" -> new Operator();
            case "STUDENT" -> new Student();
            case "TEACHER" -> new Teacher();
            default -> throw BusinessException.badRequest("不支持的用户角色");
        };
    }

    public String normalizeRole(String role) {
        return role == null ? "" : role.trim().toUpperCase();
    }

    public void applyRoleFields(User user, String major, String grade, String college,
                                String title, String area, String duty,
                                Integer permissionLevel, LocalDate entryTime) {
        user.setMajor(trimToNull(major));
        if (user instanceof Student student) {
            student.setGrade(trimToNull(grade));
            student.setCollege(trimToNull(college));
        } else if (user instanceof Teacher teacher) {
            teacher.setCollege(trimToNull(college));
            teacher.setTitle(trimToNull(title));
        } else if (user instanceof Operator operator) {
            operator.setArea(trimToNull(area));
            operator.setDuty(trimToNull(duty));
        } else if (user instanceof Admin admin) {
            admin.setPermissionLevel(permissionLevel == null ? 1 : permissionLevel);
            admin.setEntryTime(entryTime == null ? LocalDate.now() : entryTime);
        }
    }

    public void applyProfileFields(User user, String major, String grade, String college,
                                   String title, String area, String duty) {
        user.setMajor(trimToNull(major));
        if (user instanceof Student student) {
            student.setGrade(trimToNull(grade));
            student.setCollege(trimToNull(college));
        } else if (user instanceof Teacher teacher) {
            teacher.setCollege(trimToNull(college));
            teacher.setTitle(trimToNull(title));
        } else if (user instanceof Operator operator) {
            operator.setArea(trimToNull(area));
            operator.setDuty(trimToNull(duty));
        }
    }

    public String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
