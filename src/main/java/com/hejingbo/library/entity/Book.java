package com.hejingbo.library.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 图书（书目）实体。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "book")
public class Book extends BaseEntity {

    public static final String STATUS_NORMAL = "NORMAL";
    public static final String STATUS_DISCARDED = "DISCARDED";

    /** 书名 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 作者 */
    @Column(nullable = false, length = 100)
    private String author;

    /** 类型 */
    @Column(nullable = false, length = 50)
    private String type;

    /** 出版社 */
    @Column(length = 100)
    private String publisher;

    /** 还书期限天数 */
    @Column(nullable = false)
    private Integer days;

    /** 价格 */
    private Double price;

    /** 当前可借库存（不包含已被预约锁定的副本） */
    @Column(nullable = false)
    private Integer stock;

    /** 总副本数 */
    @Column(name = "total_copies", nullable = false)
    private Integer totalCopies;

    /** 图书状态：NORMAL / DISCARDED */
    @Column(nullable = false, length = 20)
    private String status = STATUS_NORMAL;

    /** 图书简介 */
    @Column(columnDefinition = "TEXT")
    private String introduction;

    /** 封面地址 */
    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    /** 图书副本集合 */
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createTime ASC")
    private List<BookCopy> bookCopies = new ArrayList<>();

    /** 相关图片附件集合 */
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("cover DESC, sortOrder ASC, createTime ASC")
    private List<BookAttachment> attachments = new ArrayList<>();

    public void addCopy(BookCopy copy) {
        copy.setBook(this);
        this.bookCopies.add(copy);
    }

    public void addAttachment(BookAttachment attachment) {
        attachment.setBook(this);
        this.attachments.add(attachment);
    }
}
