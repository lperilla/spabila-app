package com.spabila.persistence.postgres;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.shared.vo.TimeInterval;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "booking")
class BookingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "user_id", nullable = false)
    long userId;

    @Column(name = "space_id", nullable = false)
    long spaceId;

    @Column(name = "start_time", nullable = false)
    Instant startTime;

    @Column(name = "end_time", nullable = false)
    Instant endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    BookingStatus status;

    String reason;

    @Column(name = "series_id")
    String seriesId;

    String color;

    String emoji;

    static BookingEntity fromDomain(Booking booking) {
        var entity = new BookingEntity();
        entity.id = booking.id();
        entity.userId = booking.userId();
        entity.spaceId = booking.spaceId();
        entity.startTime = booking.interval().start();
        entity.endTime = booking.interval().end();
        entity.status = booking.status();
        entity.reason = booking.reason();
        entity.seriesId = booking.seriesId();
        entity.color = booking.color();
        entity.emoji = booking.emoji();
        return entity;
    }

    Booking toDomain() {
        return new Booking(id, userId, spaceId, new TimeInterval(startTime, endTime), status, reason, seriesId, color, emoji);
    }
}
