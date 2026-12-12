package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 图书管理员 / 运营人员。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("OPERATOR")
public class Operator extends User {

    /** 负责区域 */
    @Column(length = 100)
    private String area;

    /** 职务 */
    @Column(length = 100)
    private String duty;

    @Override
    public String[] hasPermission() {
        return new String[]{
                "book:manage", "user:query", "loan:manage",
                "reservation:manage", "statistics:view"
        };
    }
}
