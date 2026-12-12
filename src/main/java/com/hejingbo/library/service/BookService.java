package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.AttachmentView;
import com.hejingbo.library.dto.BookRequest;
import com.hejingbo.library.dto.BookView;
import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.BookAttachment;
import com.hejingbo.library.entity.BookCopy;
import com.hejingbo.library.repository.BookAttachmentRepository;
import com.hejingbo.library.repository.BookRepository;
import com.hejingbo.library.repository.BookSpecifications;
import com.hejingbo.library.repository.LoanRepository;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final BookAttachmentRepository attachmentRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final FileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public PageResult<BookView> search(String keyword, String type, String status,
                                       Boolean available, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<Book> result = bookRepository.findAll(
                BookSpecifications.filter(keyword, type, status, available),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createTime"))
        );
        return PageResult.of(result.map(book -> BookView.from(book, false)));
    }

    @Transactional(readOnly = true)
    public BookView detail(String id) {
        return BookView.from(requireBook(id), true);
    }

    @Transactional(readOnly = true)
    public List<String> types() {
        return bookRepository.findDistinctTypes();
    }

    @Transactional
    public BookView create(BookRequest request) {
        AuthContext.requireStaff();
        Book book = new Book();
        applyRequest(book, request);
        book.setStock(0);
        book.setTotalCopies(0);
        bookRepository.save(book);
        addCopies(book, request.copyCount());
        recalculate(book);
        bookRepository.save(book);
        return BookView.from(book, true);
    }

    @Transactional
    public BookView update(String id, BookRequest request) {
        AuthContext.requireStaff();
        Book book = requireBook(id);
        applyRequest(book, request);

        int desired = request.copyCount();
        int current = book.getBookCopies().size();
        if (desired > current) {
            addCopies(book, desired - current);
        } else if (desired < current) {
            removeCopies(book, current - desired);
        }
        recalculate(book);
        bookRepository.save(book);
        return BookView.from(book, true);
    }

    @Transactional
    public void delete(String id) {
        AuthContext.requireStaff();
        Book book = requireBook(id);
        if (loanRepository.existsByBookCopyBookId(id)) {
            throw BusinessException.badRequest("该图书存在借阅历史，不能删除；可将状态改为“已废弃”");
        }
        if (reservationRepository.existsByBookId(id)) {
            throw BusinessException.badRequest("该图书存在预约记录，不能删除；可将状态改为“已废弃”");
        }
        book.getAttachments().forEach(attachment -> fileStorageService.deleteByUrl(attachment.getUrl()));
        bookRepository.delete(book);
    }

    @Transactional
    public BookView uploadCover(String id, MultipartFile file) {
        AuthContext.requireStaff();
        Book book = requireBook(id);
        FileStorageService.StoredFile stored = fileStorageService.storeImage(file);

        for (BookAttachment attachment : book.getAttachments()) {
            if (attachment.isCover()) {
                attachment.setCover(false);
            }
        }

        BookAttachment cover = new BookAttachment();
        cover.setFileName(stored.fileName());
        cover.setOriginalName(stored.originalName());
        cover.setContentType(stored.contentType());
        cover.setFileSize(stored.size());
        cover.setUrl(stored.url());
        cover.setCover(true);
        cover.setSortOrder(0);
        book.addAttachment(cover);
        book.setCoverUrl(stored.url());
        bookRepository.save(book);
        return BookView.from(book, true);
    }

    @Transactional
    public List<AttachmentView> uploadAttachments(String id, List<MultipartFile> files) {
        AuthContext.requireStaff();
        if (files == null || files.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的图片");
        }
        Book book = requireBook(id);
        int nextSort = book.getAttachments().stream()
                .mapToInt(attachment -> attachment.getSortOrder() == null ? 0 : attachment.getSortOrder())
                .max()
                .orElse(0) + 1;

        for (MultipartFile file : files) {
            FileStorageService.StoredFile stored = fileStorageService.storeImage(file);
            BookAttachment attachment = new BookAttachment();
            attachment.setFileName(stored.fileName());
            attachment.setOriginalName(stored.originalName());
            attachment.setContentType(stored.contentType());
            attachment.setFileSize(stored.size());
            attachment.setUrl(stored.url());
            attachment.setCover(false);
            attachment.setSortOrder(nextSort++);
            book.addAttachment(attachment);
        }
        bookRepository.save(book);
        return book.getAttachments().stream().map(AttachmentView::from).toList();
    }

    @Transactional
    public void deleteAttachment(String bookId, String attachmentId) {
        AuthContext.requireStaff();
        Book book = requireBook(bookId);
        BookAttachment target = book.getAttachments().stream()
                .filter(attachment -> attachment.getId().equals(attachmentId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound("附件不存在"));
        boolean wasCover = target.isCover();
        book.getAttachments().remove(target);
        attachmentRepository.delete(target);
        fileStorageService.deleteByUrl(target.getUrl());

        if (wasCover) {
            BookAttachment nextCover = book.getAttachments().stream()
                    .filter(BookAttachment::isCover)
                    .findFirst()
                    .orElse(null);
            if (nextCover == null) {
                nextCover = book.getAttachments().stream().findFirst().orElse(null);
                if (nextCover != null) {
                    nextCover.setCover(true);
                }
            }
            book.setCoverUrl(nextCover == null ? null : nextCover.getUrl());
        }
        bookRepository.save(book);
    }

    @Transactional(readOnly = true)
    public List<AttachmentView> attachments(String bookId) {
        requireBook(bookId);
        return attachmentRepository.findByBookIdOrderByCoverDescSortOrderAscCreateTimeAsc(bookId)
                .stream()
                .map(AttachmentView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Book requireBook(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("图书不存在"));
    }

    private void applyRequest(Book book, BookRequest request) {
        String status = request.status() == null ? Book.STATUS_NORMAL : request.status().trim().toUpperCase();
        if (!Book.STATUS_NORMAL.equals(status) && !Book.STATUS_DISCARDED.equals(status)) {
            throw BusinessException.badRequest("图书状态不正确");
        }
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setType(request.type().trim());
        book.setPublisher(StringUtils.hasText(request.publisher()) ? request.publisher().trim() : null);
        book.setDays(request.days());
        book.setPrice(request.price() == null ? 0D : request.price());
        book.setStatus(status);
        book.setIntroduction(StringUtils.hasText(request.introduction()) ? request.introduction().trim() : null);
    }

    private void addCopies(Book book, int count) {
        String bookPart = book.getId().substring(0, 6).toUpperCase();
        for (int i = 0; i < count; i++) {
            BookCopy copy = new BookCopy();
            copy.setCopyCode("BK-" + bookPart + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            copy.setBorrowed(false);
            book.addCopy(copy);
        }
        book.setTotalCopies(book.getBookCopies().size());
    }

    private void removeCopies(Book book, int removeCount) {
        List<BookCopy> copies = book.getBookCopies();
        int remaining = removeCount;
        for (int i = copies.size() - 1; i >= 0 && remaining > 0; i--) {
            BookCopy copy = copies.get(i);
            boolean removable = copy.isAvailable()
                    && copy.getId() != null
                    && !loanRepository.existsByBookCopyId(copy.getId());
            if (removable) {
                copies.remove(i);
                remaining--;
            }
        }
        if (remaining > 0) {
            throw BusinessException.badRequest("可减少的副本不足：已借出、被预约或有借阅历史的副本不能删除");
        }
    }

    private void recalculate(Book book) {
        long available = book.getBookCopies().stream().filter(BookCopy::isAvailable).count();
        book.setStock((int) available);
        book.setTotalCopies(book.getBookCopies().size());
    }
}
