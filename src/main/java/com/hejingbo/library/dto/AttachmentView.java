package com.hejingbo.library.dto;

import com.hejingbo.library.entity.BookAttachment;

import java.time.LocalDateTime;

public record AttachmentView(
        String id,
        String originalName,
        String url,
        String contentType,
        Long fileSize,
        boolean cover,
        Integer sortOrder,
        LocalDateTime createTime
) {

    public static AttachmentView from(BookAttachment attachment) {
        return new AttachmentView(
                attachment.getId(),
                attachment.getOriginalName(),
                attachment.getUrl(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.isCover(),
                attachment.getSortOrder(),
                attachment.getCreateTime()
        );
    }
}
