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

/**
 * 站内消息。预约到书、逾期提醒等通过 SSE 实时推送，同时落库供历史查看。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "notification")
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 500)
    private String content;

    /** RESERVATION / OVERDUE / SYSTEM */
    @Column(nullable = false, length = 30)
    private String type;

    /** 前端跳转地址 */
    @Column(length = 200)
    private String link;

    /** 是否已读 */
    @Column(name = "is_read", nullable = false)
    private boolean readFlag;

    public boolean isRead() {
        return readFlag;
    }
}
