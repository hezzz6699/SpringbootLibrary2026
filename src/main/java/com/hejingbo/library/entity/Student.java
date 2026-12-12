package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 学生读者。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("STUDENT")
public class Student extends User {

    /** 年级 */
    @Column(length = 20)
    private String grade;

    /** 所属学院 */
    @Column(length = 100)
    private String college;

    @Override
    public String[] hasPermission() {
        return new String[]{"book:borrow", "book:reserve", "loan:self"};
    }
}
