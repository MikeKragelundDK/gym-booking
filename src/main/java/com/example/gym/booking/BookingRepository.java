package com.example.gym.booking;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("""
            select b from Booking b join fetch b.room join fetch b.member
            where b.bookingDate = :date order by b.startTime, b.endTime, b.id
            """)
    List<Booking> findForDay(LocalDate date);

    @Modifying
    @Query(value = """
            insert into booking (room_id, member_id, booking_date, start_time, end_time)
            values (:roomId, :memberId, :date, :start, :end)
            on conflict on constraint booking_exact_unique do nothing
            """, nativeQuery = true)
    int insertIfAbsent(long roomId, long memberId, LocalDate date, LocalTime start, LocalTime end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findForCancellation(long id);
}
