package com.spabila.persistence.postgres;

import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Traduce los filtros de búsqueda de reservas propias a una consulta JPA (detalle técnico del adaptador). */
final class BookingSpecifications {

    private BookingSpecifications() {
    }

    /** {@code userId} null = reservas de cualquier persona (búsqueda del administrador). */
    static Specification<BookingEntity> of(Long userId, BookingSearchCriteria c, Instant now) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (userId != null) {
                where.add(cb.equal(root.get("userId"), userId));
            }
            switch (c.status()) {
                case UPCOMING -> {
                    where.add(cb.equal(root.get("status"), BookingStatus.CONFIRMED));
                    where.add(cb.greaterThan(root.get("endTime"), now));
                }
                case PAST -> {
                    where.add(cb.equal(root.get("status"), BookingStatus.CONFIRMED));
                    where.add(cb.lessThanOrEqualTo(root.get("endTime"), now));
                }
                case CANCELLED -> where.add(cb.equal(root.get("status"), BookingStatus.CANCELLED));
                case ALL -> {
                }
            }
            if (!c.spaceIds().isEmpty()) {
                where.add(root.get("spaceId").in(c.spaceIds()));
            }
            if (c.from() != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("startTime"), c.from()));
            }
            if (c.to() != null) {
                where.add(cb.lessThan(root.get("startTime"), c.to()));
            }
            if (c.recurring() != null) {
                where.add(c.recurring() ? cb.isNotNull(root.get("seriesId")) : cb.isNull(root.get("seriesId")));
            }
            if (c.text() != null) {
                where.add(cb.like(cb.lower(root.<String>get("reason")),
                        "%" + escapeLike(c.text().toLowerCase(Locale.ROOT)) + "%", '\\'));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
