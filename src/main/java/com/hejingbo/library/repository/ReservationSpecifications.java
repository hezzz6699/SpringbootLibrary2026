package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.Reservation;
import com.hejingbo.library.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class ReservationSpecifications {

    private ReservationSpecifications() {
    }

    public static Specification<Reservation> filter(String keyword, String status, String userId) {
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
                Join<Reservation, Book> book = root.join("book");
                Join<Reservation, User> user = root.join("user");
                predicates.add(cb.or(
                        cb.like(cb.lower(book.get("title")), like),
                        cb.like(cb.lower(user.get("name")), like),
                        cb.like(cb.lower(user.get("phone")), like)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
