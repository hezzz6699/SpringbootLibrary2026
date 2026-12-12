package com.hejingbo.library.service;

import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.ReservationView;
import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.BookCopy;
import com.hejingbo.library.entity.Reservation;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.BookCopyRepository;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.repository.ReservationSpecifications;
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
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private static final List<String> ACTIVE_STATUSES = List.of(Reservation.STATUS_WAITING, Reservation.STATUS_READY);

    private final ReservationRepository reservationRepository;
    private final BookCopyRepository bookCopyRepository;
    private final UserRepository userRepository;
    private final BookService bookService;
    private final NotificationService notificationService;

    @Value("${app.reservation-hold-hours:48}")
    private long holdHours;

    @Transactional
    public ReservationView create(String bookId, User currentUser) {
        Book book = bookService.requireBook(bookId);
        if (!Book.STATUS_NORMAL.equals(book.getStatus())) {
            throw BusinessException.badRequest("该图书已废弃，不能预约");
        }
        if (book.getStock() != null && book.getStock() > 0) {
            throw BusinessException.badRequest("当前有可借副本，请直接借阅");
        }
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> BusinessException.unauthorized("用户不存在"));
        if (reservationRepository.existsByUserIdAndBookIdAndStatusIn(user.getId(), bookId, ACTIVE_STATUSES)) {
            throw BusinessException.badRequest("你已经预约过这本书，请勿重复预约");
        }

        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setUser(user);
        reservation.setReserveTime(LocalDateTime.now());
        reservation.setStatus(Reservation.STATUS_WAITING);
        reservation.setNotified(false);
        reservationRepository.save(reservation);

        long position = queuePosition(reservation);
        notificationService.create(user, "预约成功",
                "《" + book.getTitle() + "》已加入预约队列，当前排在第 " + position + " 位。",
                "RESERVATION", "#/reservations");
        return ReservationView.from(reservation, position);
    }

    @Transactional(readOnly = true)
    public PageResult<ReservationView> search(String keyword, String status, String userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<Reservation> result = reservationRepository.findAll(
                ReservationSpecifications.filter(keyword, status, userId),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "reserveTime"))
        );
        return PageResult.of(result.map(reservation -> ReservationView.from(reservation, queuePosition(reservation))));
    }

    @Transactional
    public void cancel(String id, User currentUser) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("预约记录不存在"));
        if (!reservation.getUser().getId().equals(currentUser.getId()) && !AuthContext.isStaff()) {
            throw BusinessException.forbidden("无权取消该预约");
        }
        if (Reservation.STATUS_CANCELLED.equals(reservation.getStatus())) {
            return;
        }
        if (!ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw BusinessException.badRequest("当前预约状态不能取消");
        }

        Book book = reservation.getBook();
        if (Reservation.STATUS_READY.equals(reservation.getStatus())) {
            BookCopy heldCopy = bookCopyRepository.findFirstByReservedForId(reservation.getUser().getId()).orElse(null);
            if (heldCopy != null && heldCopy.getBook().getId().equals(book.getId())) {
                releaseAndPromote(book, heldCopy);
            }
        }
        reservation.setStatus(Reservation.STATUS_CANCELLED);
        reservationRepository.save(reservation);
        notificationService.create(reservation.getUser(), "预约已取消",
                "《" + book.getTitle() + "》的预约已取消。", "RESERVATION", "#/reservations");
    }

    /**
     * 归还副本时调用：优先把副本锁定给队列中的下一位读者。
     *
     * @return true 表示副本已被预约锁定，false 表示没有等待队列
     */
    @Transactional
    public boolean onReturn(Book book, BookCopy copy) {
        Reservation next = reservationRepository
                .findFirstByBookIdAndStatusOrderByReserveTimeAsc(book.getId(), Reservation.STATUS_WAITING)
                .orElse(null);
        if (next == null) {
            return false;
        }
        makeReady(next, copy);
        return true;
    }

    /**
     * 定时释放超时未取的预约，并顺延给下一位。
     */
    @Scheduled(fixedDelay = 10 * 60 * 1000, initialDelay = 60 * 1000)
    @Transactional
    public void expireReservations() {
        List<Reservation> expired = reservationRepository.findByStatusAndExpireTimeBefore(
                Reservation.STATUS_READY, LocalDateTime.now());
        for (Reservation reservation : expired) {
            Book book = reservation.getBook();
            BookCopy copy = bookCopyRepository.findFirstByReservedForId(reservation.getUser().getId()).orElse(null);
            reservation.setStatus(Reservation.STATUS_EXPIRED);
            reservationRepository.save(reservation);
            notificationService.create(reservation.getUser(), "预约已过期",
                    "《" + book.getTitle() + "》的预约已超过保留时间，已自动取消。",
                    "RESERVATION", "#/reservations");
            if (copy != null && copy.getBook().getId().equals(book.getId())) {
                releaseAndPromote(book, copy);
            }
            log.info("预约 {} 已过期", reservation.getId());
        }
    }

    private void releaseAndPromote(Book book, BookCopy copy) {
        copy.setReservedFor(null);
        copy.setReservedAt(null);
        bookCopyRepository.save(copy);

        Reservation next = reservationRepository
                .findFirstByBookIdAndStatusOrderByReserveTimeAsc(book.getId(), Reservation.STATUS_WAITING)
                .orElse(null);
        if (next != null) {
            makeReady(next, copy);
        } else {
            recalculateStock(book);
        }
    }

    private void makeReady(Reservation reservation, BookCopy copy) {
        LocalDateTime now = LocalDateTime.now();
        reservation.setStatus(Reservation.STATUS_READY);
        reservation.setReadyTime(now);
        reservation.setExpireTime(now.plusHours(holdHours));
        reservation.setNotified(true);
        reservationRepository.save(reservation);

        copy.setReservedFor(reservation.getUser());
        copy.setReservedAt(now);
        copy.setBorrowed(false);
        bookCopyRepository.save(copy);
        recalculateStock(reservation.getBook());

        notificationService.create(reservation.getUser(), "预约到书通知",
                "你预约的《" + reservation.getBook().getTitle() + "》已到馆，请在 "
                        + holdHours + " 小时内到馆借阅，逾期预约将自动取消。",
                "RESERVATION", "#/reservations");
    }

    private void recalculateStock(Book book) {
        long available = book.getBookCopies().stream().filter(BookCopy::isAvailable).count();
        book.setStock((int) available);
    }

    private long queuePosition(Reservation reservation) {
        if (!Reservation.STATUS_WAITING.equals(reservation.getStatus())) {
            return 0;
        }
        return reservationRepository.countByBookIdAndStatusAndReserveTimeBefore(
                reservation.getBook().getId(), Reservation.STATUS_WAITING, reservation.getReserveTime()) + 1;
    }
}
