package com.spabila.persistence.postgres;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.PageResult;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
class PostgresBookingAdapter implements BookingPort {

    private static final String OVERLAP_CONSTRAINT = "booking_no_overlap";

    private final BookingJpaRepository jpa;
    private final EntityManager entityManager;

    PostgresBookingAdapter(BookingJpaRepository jpa, EntityManager entityManager) {
        this.jpa = jpa;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Booking createIfAvailable(Booking booking) {
        return saveFailingOnOverlap(booking);
    }

    @Override
    @Transactional
    public Booking update(Booking booking) {
        return saveFailingOnOverlap(booking);
    }

    @Override
    @Transactional
    public List<Booking> createAllIfAvailable(List<Booking> bookings) {
        return bookings.stream().map(this::saveFailingOnOverlap).toList();
    }

    @Override
    @Transactional
    public List<Booking> updateAll(List<Booking> bookings) {
        return bookings.stream().map(this::saveFailingOnOverlap).toList();
    }

    @Override
    @Transactional
    public void deleteByUser(long userId) {
        jpa.deleteAllByUser(userId);
    }

    @Override
    public List<Booking> findConfirmedBySeries(String seriesId) {
        return jpa.findBySeriesIdAndStatusOrderByStartTime(seriesId, BookingStatus.CONFIRMED)
                .stream().map(BookingEntity::toDomain).toList();
    }

    private Booking saveFailingOnOverlap(Booking booking) {
        try {
            // saveAndFlush fuerza el INSERT/UPDATE ahora, para que la restricción de exclusión falle aquí.
            return jpa.saveAndFlush(BookingEntity.fromDomain(booking)).toDomain();
        } catch (DataIntegrityViolationException e) {
            if (causeMentions(e, OVERLAP_CONSTRAINT)) {
                throw new RuleViolationException("SLOT_UNAVAILABLE", "El espacio ya está reservado en ese horario");
            }
            throw e;
        }
    }

    @Override
    public List<Booking> findConfirmedByLocationBetween(long locationId, Instant from, Instant to) {
        return jpa.findByLocationBetween(locationId, BookingStatus.CONFIRMED, from, to)
                .stream().map(BookingEntity::toDomain).toList();
    }

    @Override
    public Optional<Booking> findById(long id) {
        return jpa.findById(id).map(BookingEntity::toDomain);
    }

    @Override
    public List<Booking> findConfirmedByUser(long userId, Instant from) {
        return jpa.findByUserIdAndStatusAndEndTimeAfterOrderByStartTime(userId, BookingStatus.CONFIRMED, from)
                .stream().map(BookingEntity::toDomain).toList();
    }

    @Override
    public PageResult<Booking> search(long userId, BookingSearchCriteria criteria, Instant now) {
        return page(userId, criteria, now);
    }

    @Override
    public PageResult<Booking> searchAll(BookingSearchCriteria criteria, Instant now) {
        return page(null, criteria, now);
    }

    private PageResult<Booking> page(Long userId, BookingSearchCriteria criteria, Instant now) {
        Sort sort = criteria.newestFirst()
                ? Sort.by(Sort.Order.desc("startTime"), Sort.Order.desc("id"))
                : Sort.by(Sort.Order.asc("startTime"), Sort.Order.asc("id"));
        Page<BookingEntity> page = jpa.findAll(BookingSpecifications.of(userId, criteria, now),
                PageRequest.of(criteria.page(), criteria.size(), sort));
        return new PageResult<>(page.getContent().stream().map(BookingEntity::toDomain).toList(),
                criteria.page(), criteria.size(), page.getTotalElements());
    }

    @Override
    public Set<Long> findSpaceIds(long userId, BookingSearchCriteria criteria, Instant now) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(Long.class);
        var root = query.from(BookingEntity.class);
        query.select(root.<Long>get("spaceId")).distinct(true)
                .where(BookingSpecifications.of(userId, criteria.withSpaceIds(Set.of()), now)
                        .toPredicate(root, query, cb));
        return new HashSet<>(entityManager.createQuery(query).getResultList());
    }

    @Override
    public List<Booking> findConfirmedBySpaceBetween(long spaceId, Instant from, Instant to) {
        return jpa.findBySpaceIdAndStatusAndStartTimeBeforeAndEndTimeAfterOrderByStartTime(
                        spaceId, BookingStatus.CONFIRMED, to, from)
                .stream().map(BookingEntity::toDomain).toList();
    }

    @Override
    public List<Booking> findFutureConfirmedBySpace(long spaceId, Instant from) {
        return jpa.findBySpaceIdAndStatusAndEndTimeAfter(spaceId, BookingStatus.CONFIRMED, from).stream()
                .map(BookingEntity::toDomain).toList();
    }

    @Override
    public List<Booking> findFutureConfirmedByLocation(long locationId, Instant from) {
        return jpa.findByLocation(locationId, BookingStatus.CONFIRMED, from).stream()
                .map(BookingEntity::toDomain).toList();
    }

    @Override
    public List<Booking> findUpcoming(Instant from) {
        return jpa.findByStatusAndEndTimeAfterOrderByStartTime(BookingStatus.CONFIRMED, from).stream()
                .map(BookingEntity::toDomain).toList();
    }

    private static boolean causeMentions(Throwable error, String text) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(text)) {
                return true;
            }
        }
        return false;
    }
}
