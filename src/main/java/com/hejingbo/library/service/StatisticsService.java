package com.hejingbo.library.service;

import com.hejingbo.library.dto.LoanView;
import com.hejingbo.library.dto.MonthlyBorrowView;
import com.hejingbo.library.dto.OverviewView;
import com.hejingbo.library.dto.PopularBookView;
import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.Loan;
import com.hejingbo.library.entity.Reservation;
import com.hejingbo.library.repository.BookRepository;
import com.hejingbo.library.repository.LoanRepository;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public OverviewView overview() {
        List<Book> books = bookRepository.findAll();
        long totalCopies = books.stream()
                .mapToLong(book -> book.getTotalCopies() == null ? 0 : book.getTotalCopies())
                .sum();
        long discarded = books.stream().filter(book -> Book.STATUS_DISCARDED.equals(book.getStatus())).count();

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime endOfToday = startOfToday.plusDays(1);

        return new OverviewView(
                books.size(),
                totalCopies,
                userRepository.count(),
                loanRepository.countByStatusIn(List.of(Loan.STATUS_BORROWED, Loan.STATUS_OVERDUE)),
                loanRepository.countByStatus(Loan.STATUS_OVERDUE),
                reservationRepository.countByStatusIn(List.of(Reservation.STATUS_WAITING, Reservation.STATUS_READY)),
                loanRepository.countByBorrowDateBetween(startOfToday, endOfToday),
                discarded
        );
    }

    @Transactional(readOnly = true)
    public List<PopularBookView> popularBooks() {
        List<Object[]> rows = loanRepository.findPopularBooks(PageRequest.of(0, 5));
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : rows) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        List<PopularBookView> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            bookRepository.findById(entry.getKey()).ifPresent(book ->
                    result.add(new PopularBookView(
                            book.getId(),
                            book.getTitle(),
                            book.getAuthor(),
                            book.getCoverUrl(),
                            entry.getValue()
                    )));
        }
        result.sort((a, b) -> Long.compare(b.borrowCount(), a.borrowCount()));
        return result.stream().limit(5).toList();
    }

    @Transactional(readOnly = true)
    public List<MonthlyBorrowView> monthlyBorrows() {
        YearMonth current = YearMonth.now();
        YearMonth start = current.minusMonths(5);
        LocalDateTime startTime = start.atDay(1).atStartOfDay();
        List<LocalDateTime> dates = loanRepository.findBorrowDatesAfter(startTime);

        Map<YearMonth, Long> counts = new HashMap<>();
        for (LocalDateTime date : dates) {
            counts.merge(YearMonth.from(date), 1L, Long::sum);
        }
        List<MonthlyBorrowView> result = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            YearMonth month = start.plusMonths(i);
            result.add(new MonthlyBorrowView(month.toString(), counts.getOrDefault(month, 0L)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<LoanView> recentLoans() {
        return loanRepository.findAll(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "borrowDate")))
                .stream()
                .map(LoanView::from)
                .toList();
    }
}
