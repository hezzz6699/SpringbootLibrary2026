package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 教师读者。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("TEACHER")
public class Teacher extends User {

    /** 所属学院 */
    @Column(length = 100)
    private String college;

    /** 职称 */
    @Column(length = 50)
    private String title;

    @Override
    public String[] hasPermission() {
        return new String[]{"book:borrow", "book:reserve", "loan:self"};
    }
}
