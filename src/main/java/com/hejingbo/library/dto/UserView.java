package com.hejingbo.library.dto;

import com.hejingbo.library.entity.Admin;
import com.hejingbo.library.entity.Operator;
import com.hejingbo.library.entity.Student;
import com.hejingbo.library.entity.Teacher;
import com.hejingbo.library.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public record UserView(
        String id,
        String name,
        String phone,
        String role,
        String major,
        LocalDateTime loginTime,
        boolean enabled,
        LocalDateTime createTime,
        String grade,
        String college,
        String title,
        String area,
        String duty,
        Integer permissionLevel,
        LocalDate entryTime,
        List<String> permissions
) {

    public static UserView from(User user) {
        String grade = null;
        String college = null;
        String title = null;
        String area = null;
        String duty = null;
        Integer permissionLevel = null;
        LocalDate entryTime = null;

        if (user instanceof Student student) {
            grade = student.getGrade();
            college = student.getCollege();
        } else if (user instanceof Teacher teacher) {
            college = teacher.getCollege();
            title = teacher.getTitle();
        } else if (user instanceof Operator operator) {
            area = operator.getArea();
            duty = operator.getDuty();
        } else if (user instanceof Admin admin) {
            permissionLevel = admin.getPermissionLevel();
            entryTime = admin.getEntryTime();
        }

        return new UserView(
                user.getId(),
                user.getName(),
                user.getPhone(),
                user.getRole(),
                user.getMajor(),
                user.getLoginTime(),
                Boolean.TRUE.equals(user.getEnabled()),
                user.getCreateTime(),
                grade,
                college,
                title,
                area,
                duty,
                permissionLevel,
                entryTime,
                Arrays.asList(user.hasPermission())
        );
    }
}
