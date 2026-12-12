package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.LoanView;
import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.BookCopy;
import com.hejingbo.library.entity.Loan;
import com.hejingbo.library.entity.Reservation;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.BookCopyRepository;
import com.hejingbo.library.repository.BookRepository;
import com.hejingbo.library.repository.LoanRepository;
import com.hejingbo.library.repository.LoanSpecifications;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.repository.UserRepository;
import com.hejingbo.library.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {

    private static final Logger log = LoggerFactory.getLogger(LoanService.class);
    private static final List<String> ACTIVE_STATUSES = List.of(Loan.STATUS_BORROWED, Loan.STATUS_OVERDUE);

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final BookCopyRepository bookCopyRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final BookService bookService;
    private final ReservationService reservationService;
    private final NotificationService notificationService;

    @Value("${app.borrow-limit:5}")
    private int borrowLimit;

    @Transactional
    public LoanView borrow(String bookId, User currentUser) {
        Book book = bookService.requireBook(bookId);
        if (!Book.STATUS_NORMAL.equals(book.getStatus())) {
            throw BusinessException.badRequest("该图书已废弃，不能借阅");
        }
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> BusinessException.unauthorized("用户不存在"));

        if (loanRepository.existsByUserIdAndBookCopyBookIdAndStatusIn(user.getId(), bookId, ACTIVE_STATUSES)) {
            throw BusinessException.badRequest("你还有这本书未归还，不能重复借阅");
        }
        long activeLoans = loanRepository.countByUserIdAndStatusIn(user.getId(), ACTIVE_STATUSES);
        if (activeLoans >= borrowLimit) {
            throw BusinessException.badRequest("同时借阅数量不能超过 " + borrowLimit + " 本，请先归还部分图书");
        }

        Reservation readyReservation = reservationRepository
                .findFirstByUserIdAndBookIdAndStatusOrderByReserveTimeAsc(
                        user.getId(), bookId, Reservation.STATUS_READY)
                .orElse(null);

        BookCopy copy;
        if (readyReservation != null) {
            copy = bookCopyRepository.findFirstByBookIdAndReservedForId(bookId, user.getId())
                    .orElseThrow(() -> BusinessException.badRequest("预约副本异常，请联系管理员"));
            copy.setReservedFor(null);
            copy.setReservedAt(null);
            readyReservation.setStatus(Reservation.STATUS_FULFILLED);
            reservationRepository.save(readyReservation);
        } else {
            copy = bookCopyRepository
                    .findFirstByBookIdAndBorrowedFalseAndReservedForIsNullOrderByCreateTimeAsc(bookId)
                    .orElseThrow(() -> BusinessException.badRequest("暂无可借副本，你可以预约该书"));
        }

        LocalDateTime now = LocalDateTime.now();
        copy.setBorrowed(true);
        copy.setReservedFor(null);
        copy.setReservedAt(null);
        bookCopyRepository.save(copy);
        recalculateStock(book);
        bookRepository.save(book);

        Loan loan = new Loan();
        loan.setBookCopy(copy);
        loan.setUser(user);
        loan.setBorrowDate(now);
        loan.setDueDate(now.plusDays(book.getDays() == null ? 30 : book.getDays()));
        loan.setStatus(Loan.STATUS_BORROWED);
        loan.setOverdueNotified(false);
        loanRepository.save(loan);
        return LoanView.from(loan);
    }

    @Transactional
    public LoanView returnBook(String loanId, User currentUser) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> BusinessException.notFound("借阅记录不存在"));
        if (Loan.STATUS_RETURNED.equals(loan.getStatus())) {
            throw BusinessException.badRequest("该借阅记录已归还");
        }
        if (!loan.getUser().getId().equals(currentUser.getId()) && !AuthContext.isStaff()) {
            throw BusinessException.forbidden("只能归还自己的借阅记录");
        }

        BookCopy copy = loan.getBookCopy();
        Book book = copy.getBook();
        copy.setBorrowed(false);
        copy.setReservedFor(null);
        copy.setReservedAt(null);
        loan.setReturnDate(LocalDateTime.now());
        loan.setStatus(Loan.STATUS_RETURNED);

        boolean heldForReservation = reservationService.onReturn(book, copy);
        if (!heldForReservation) {
            recalculateStock(book);
        }
        bookCopyRepository.save(copy);
        bookRepository.save(book);
        loanRepository.save(loan);
        return LoanView.from(loan);
    }

    @Transactional(readOnly = true)
    public PageResult<LoanView> search(String keyword, String status, String userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<Loan> result = loanRepository.findAll(
                LoanSpecifications.filter(keyword, status, userId),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "borrowDate"))
        );
        return PageResult.of(result.map(LoanView::from));
    }

    /**
     * 每小时把到期的借阅标记为超期，并推送一次逾期提醒。
     */
    @Scheduled(fixedDelay = 60 * 60 * 1000, initialDelay = 60 * 1000)
    @Transactional
    public void markOverdueLoans() {
        List<Loan> overdue = loanRepository.findByStatusAndDueDateBefore(Loan.STATUS_BORROWED, LocalDateTime.now());
        for (Loan loan : overdue) {
            loan.setStatus(Loan.STATUS_OVERDUE);
            if (!loan.isOverdueNotified()) {
                loan.setOverdueNotified(true);
                notificationService.create(loan.getUser(), "图书逾期提醒",
                        "《" + loan.getBookCopy().getBook().getTitle() + "》已超过应还日期，请尽快归还。",
                        "OVERDUE", "#/loans");
            }
            loanRepository.save(loan);
        }
        if (!overdue.isEmpty()) {
            log.info("已更新 {} 条逾期借阅记录", overdue.size());
        }
    }

    private void recalculateStock(Book book) {
        long available = book.getBookCopies().stream().filter(BookCopy::isAvailable).count();
        book.setStock((int) available);
    }
}
