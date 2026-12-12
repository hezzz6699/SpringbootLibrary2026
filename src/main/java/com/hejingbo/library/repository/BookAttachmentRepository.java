package com.hejingbo.library.repository;

import com.hejingbo.library.entity.BookAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookAttachmentRepository extends JpaRepository<BookAttachment, String> {

    List<BookAttachment> findByBookIdOrderByCoverDescSortOrderAscCreateTimeAsc(String bookId);

    long countByBookId(String bookId);
}
