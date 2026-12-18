package com.example.gym.booking;

import com.example.gym.directory.MemberRepository;
import com.example.gym.directory.RoomRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private static final LocalTime OPENING = LocalTime.of(6, 0);
    private static final LocalTime CLOSING = LocalTime.of(23, 0);

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final MemberRepository members;

    public BookingService(BookingRepository bookings, RoomRepository rooms, MemberRepository members) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.members = members;
    }

    @Transactional(readOnly = true)
    public List<Booking> bookingsFor(LocalDate date) {
        return bookings.findForDay(date);
    }

    @Transactional
    public void book(long memberId, long roomId, LocalDate date, LocalTime start, LocalTime end) {
        validateTime("startTime", start);
        validateTime("endTime", end);
        if (!start.isBefore(end)) {
            throw new Rejection("endTime", "End time must be after start time.");
        }
        if (!members.existsById(memberId)) {
            throw new Rejection("memberId", "Choose an existing member.");
        }
        if (!rooms.existsById(roomId)) {
            throw new Rejection("roomId", "Choose an existing room.");
        }
        if (bookings.insertIfAbsent(roomId, memberId, date, start, end) == 0) {
            throw new Rejection(null, "This booking already exists.");
        }
    }

    @Transactional
    public Optional<LocalDate> cancel(long id) {
        return bookings.findForCancellation(id).map(booking -> {
            bookings.delete(booking);
            return booking.getBookingDate();
        });
    }

    private void validateTime(String field, LocalTime time) {
        if (time.isBefore(OPENING) || time.isAfter(CLOSING)) {
            throw new Rejection(field, "Choose a time between 06:00 and 23:00.");
        }
        if (time.getMinute() % 15 != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new Rejection(field, "Choose a time in 15-minute increments.");
        }
    }

    public static class Rejection extends RuntimeException {
        private final String field;

        Rejection(String field, String message) {
            super(message);
            this.field = field;
        }

        public String field() {
            return field;
        }
    }
}
