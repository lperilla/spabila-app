package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;

/** Traduce los criterios de búsqueda de intentos de acceso a una consulta JPA. */
final class LoginAttemptSpecifications {

    private LoginAttemptSpecifications() {
    }

    static Specification<LoginAttemptEntity> matching(LoginAttemptSearchCriteria c, Instant now) {
        return (root, query, cb) -> {
            var where = new ArrayList<Predicate>();
            if (c.email() != null) {
                where.add(cb.equal(root.<String>get("email"), c.email()));
            }
            if (c.text() != null) {
                where.add(cb.like(cb.lower(root.<String>get("email")), "%" + escapeLike(c.text()) + "%", '\\'));
            }
            var lockedUntil = root.<Instant>get("lockedUntil");
            switch (c.lock()) {
                case LOCKED -> where.add(cb.greaterThan(lockedUntil, now));
                case NOT_LOCKED -> where.add(cb.or(cb.isNull(lockedUntil), cb.lessThanOrEqualTo(lockedUntil, now)));
                case ALL -> { }
            }
            if (c.minFailures() != null) {
                where.add(cb.greaterThanOrEqualTo(root.<Integer>get("failures"), c.minFailures()));
            }
            if (c.from() != null) {
                where.add(cb.greaterThanOrEqualTo(root.<Instant>get("lastFailureAt"), c.from()));
            }
            if (c.to() != null) {
                where.add(cb.lessThan(root.<Instant>get("lastFailureAt"), c.to()));
            }
            return cb.and(where.toArray(new Predicate[0]));
        };
    }

    static String sortProperty(LoginAttemptSearchCriteria.SortField field) {
        return switch (field) {
            case EMAIL -> "email";
            case FAILURES -> "failures";
            case LAST_FAILURE -> "lastFailureAt";
            case LOCKED_UNTIL -> "lockedUntil";
        };
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
