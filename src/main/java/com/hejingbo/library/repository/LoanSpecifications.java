package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.BookCopy;
import com.hejingbo.library.entity.Loan;
import com.hejingbo.library.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class LoanSpecifications {

    private LoanSpecifications() {
    }

    public static Specification<Loan> filter(String keyword, String status, String userId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(userId)) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                Join<Loan, BookCopy> copy = root.join("bookCopy");
                Join<BookCopy, Book> book = copy.join("book");
                Join<Loan, User> user = root.join("user");
                predicates.add(cb.or(
                        cb.like(cb.lower(book.get("title")), like),
                        cb.like(cb.lower(user.get("name")), like),
                        cb.like(cb.lower(user.get("phone")), like),
                        cb.like(cb.lower(copy.get("copyCode")), like)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
