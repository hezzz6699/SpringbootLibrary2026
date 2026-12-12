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
 * 借阅记录。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "loan")
public class Loan extends BaseEntity {

    public static final String STATUS_BORROWED = "BORROWED";
    public static final String STATUS_RETURNED = "RETURNED";
    public static final String STATUS_OVERDUE = "OVERDUE";

    /** 图书副本 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_copy_id", nullable = false)
    private BookCopy bookCopy;

    /** 借阅用户 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 借书日期 */
    @Column(name = "borrow_date", nullable = false)
    private LocalDateTime borrowDate;

    /** 还书日期 */
    @Column(name = "return_date")
    private LocalDateTime returnDate;

    /** 应还日期（根据图书 days 属性计算） */
    @Column(name = "due_date", nullable = false)
    private LocalDateTime dueDate;

    /** 状态：BORROWED / RETURNED / OVERDUE */
    @Column(nullable = false, length = 20)
    private String status;

    /** 是否已经发送过逾期提醒，避免定时任务重复推送 */
    @Column(name = "overdue_notified", nullable = false)
    private boolean overdueNotified;
}
