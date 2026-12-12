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
 * 图书预约。无可借副本时进入等待队列，副本归还后按先来后到锁定副本并推送通知。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reservation")
public class Reservation extends BaseEntity {

    public static final String STATUS_WAITING = "WAITING";
    public static final String STATUS_READY = "READY";
    public static final String STATUS_FULFILLED = "FULFILLED";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_EXPIRED = "EXPIRED";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 预约时间 */
    @Column(name = "reserve_time", nullable = false)
    private LocalDateTime reserveTime;

    /** 到书时间 */
    @Column(name = "ready_time")
    private LocalDateTime readyTime;

    /** 保留截止时间 */
    @Column(name = "expire_time")
    private LocalDateTime expireTime;

    /** WAITING / READY / FULFILLED / CANCELLED / EXPIRED */
    @Column(nullable = false, length = 20)
    private String status;

    /** 是否已推送过到书通知 */
    @Column(nullable = false)
    private boolean notified;
}
