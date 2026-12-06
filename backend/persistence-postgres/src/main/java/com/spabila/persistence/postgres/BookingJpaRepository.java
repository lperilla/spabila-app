package com.spabila.persistence.postgres;

import com.spabila.domain.booking.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

interface BookingJpaRepository extends JpaRepository<BookingEntity, Long>, JpaSpecificationExecutor<BookingEntity> {

    @Modifying
    @Query("delete from BookingEntity b where b.userId = :userId")
    void deleteAllByUser(@Param("userId") long userId);

    List<BookingEntity> findBySpaceIdAndStatusAndEndTimeAfter(long spaceId, BookingStatus status, Instant from);

    List<BookingEntity> findBySeriesIdAndStatusOrderByStartTime(String seriesId, BookingStatus status);

    List<BookingEntity> findByStatusAndEndTimeAfterOrderByStartTime(BookingStatus status, Instant from);

    List<BookingEntity> findByUserIdAndStatusAndEndTimeAfterOrderByStartTime(long userId, BookingStatus status,
                                                                             Instant from);

    List<BookingEntity> findBySpaceIdAndStatusAndStartTimeBeforeAndEndTimeAfterOrderByStartTime(
            long spaceId, BookingStatus status, Instant to, Instant from);

    @Query("""
            select b from BookingEntity b
            where b.status = :status and b.endTime > :from
              and b.spaceId in (select s.id from SpaceEntity s where s.locationId = :locationId)
            """)
    List<BookingEntity> findByLocation(@Param("locationId") long locationId,
                                       @Param("status") BookingStatus status,
                                       @Param("from") Instant from);

    @Query("""
            select b from BookingEntity b
            where b.status = :status and b.startTime < :to and b.endTime > :from
              and b.spaceId in (select s.id from SpaceEntity s where s.locationId = :locationId)
            order by b.startTime
            """)
    List<BookingEntity> findByLocationBetween(@Param("locationId") long locationId,
                                              @Param("status") BookingStatus status,
                                              @Param("from") Instant from, @Param("to") Instant to);
}
