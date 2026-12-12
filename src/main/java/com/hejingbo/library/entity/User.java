package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 用户抽象父类。
 *
 * <p>使用单表继承保存 Admin / Operator / Student / Teacher，
 * 通过 user_type 区分具体类型，同时保留 role 字段供前端展示。</p>
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sys_user")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "user_type", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class User extends BaseEntity {

    /** 姓名 */
    @Column(nullable = false, length = 50)
    private String name;

    /** BCrypt 加密后的密码 */
    @Column(nullable = false, length = 100)
    private String password;

    /** 手机号，登录账号 */
    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    /** 角色：ADMIN / OPERATOR / STUDENT / TEACHER */
    @Column(nullable = false, length = 20)
    private String role;

    /** 专业 */
    @Column(length = 100)
    private String major;

    /** 最后一次登录时间 */
    @Column(name = "login_time")
    private LocalDateTime loginTime;

    /** 是否启用 */
    @Column(nullable = false)
    private Boolean enabled = Boolean.TRUE;

    /** 当前角色可执行的操作权限，供前端菜单与按钮控制。 */
    public abstract String[] hasPermission();
}
