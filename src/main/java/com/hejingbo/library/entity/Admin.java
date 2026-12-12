package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 管理员。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("ADMIN")
public class Admin extends User {

    /** 权限等级 */
    @Column(name = "permission_level")
    private Integer permissionLevel;

    /** 入职时间 */
    @Column(name = "entry_time")
    private LocalDate entryTime;

    @Override
    public String[] hasPermission() {
        return new String[]{
                "book:manage", "user:manage", "loan:manage",
                "reservation:manage", "log:view", "statistics:view"
        };
    }
}
