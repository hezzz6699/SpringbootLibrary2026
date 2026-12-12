package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Book;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class BookSpecifications {

    private BookSpecifications() {
    }

    public static Specification<Book> filter(String keyword, String type, String status, Boolean available) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("author")), like),
                        cb.like(cb.lower(root.get("publisher")), like)
                ));
            }
            if (StringUtils.hasText(type)) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (available != null) {
                predicates.add(available
                        ? cb.greaterThan(root.get("stock"), 0)
                        : cb.equal(root.get("stock"), 0));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
