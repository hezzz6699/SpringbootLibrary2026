package com.hejingbo.library.repository;

import com.hejingbo.library.entity.OperationLog;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class OperationLogSpecifications {

    private OperationLogSpecifications() {
    }

    public static Specification<OperationLog> filter(String keyword, Boolean success) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("userName")), like),
                        cb.like(cb.lower(root.get("action")), like),
                        cb.like(cb.lower(root.get("uri")), like)
                ));
            }
            if (success != null) {
                predicates.add(cb.equal(root.get("success"), success));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
