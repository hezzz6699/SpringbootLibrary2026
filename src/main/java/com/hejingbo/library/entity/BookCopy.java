package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 图书副本。一本书可以有多个副本，借还以副本为单位。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "book_copy")
public class BookCopy extends BaseEntity {

    /** 属于哪种书 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    /** 副本编号 */
    @Column(name = "copy_code", nullable = false, unique = true, length = 50)
    private String copyCode;

    /** 借阅状态：true 为已借出，false 为未借阅 */
    @Column(name = "is_borrowed", nullable = false)
    private boolean borrowed;

    /** 被哪个预约读者锁定（预约到书后保留副本） */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reserved_for_id")
    private User reservedFor;

    /** 锁定时间 */
    @Column(name = "reserved_at")
    private LocalDateTime reservedAt;

    public boolean isAvailable() {
        return !borrowed && reservedFor == null;
    }
}
