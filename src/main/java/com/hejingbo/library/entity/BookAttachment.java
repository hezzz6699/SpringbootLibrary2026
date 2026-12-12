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
 * 图书图片附件。封面也是附件的一种（cover = true）。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "book_attachment")
public class BookAttachment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    /** 服务器保存的文件名 */
    @Column(name = "file_name", nullable = false, length = 200)
    private String fileName;

    /** 原始文件名 */
    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    /** MIME 类型 */
    @Column(name = "content_type", length = 100)
    private String contentType;

    /** 文件大小（字节） */
    @Column(name = "file_size")
    private Long fileSize;

    /** 访问地址 */
    @Column(nullable = false, length = 500)
    private String url;

    /** 是否为封面 */
    @Column(nullable = false)
    private boolean cover;

    /** 排序号 */
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
