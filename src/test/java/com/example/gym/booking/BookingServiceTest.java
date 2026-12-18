package com.example.gym.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.gym.directory.MemberRepository;
import com.example.gym.directory.RoomRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 18);

    @Mock BookingRepository bookings;
    @Mock MemberRepository members;
    @Mock RoomRepository rooms;
    @InjectMocks BookingService service;

    @ParameterizedTest
    @CsvSource({"06:00,06:15", "17:00,18:00", "22:45,23:00"})
    void acceptsValidIntervals(String start, String end) {
        LocalTime from = LocalTime.parse(start);
        LocalTime to = LocalTime.parse(end);
        when(members.existsById(1L)).thenReturn(true);
        when(rooms.existsById(2L)).thenReturn(true);
        when(bookings.insertIfAbsent(2, 1, DATE, from, to)).thenReturn(1);

        service.book(1, 2, DATE, from, to);

        verify(bookings).insertIfAbsent(2, 1, DATE, from, to);
    }

    @ParameterizedTest
    @CsvSource({
        "05:45,06:15,startTime", "22:45,23:15,endTime",
        "17:00,17:00,endTime", "18:00,17:00,endTime",
        "17:01,18:00,startTime", "17:00,18:00:01,endTime"
    })
    void rejectsInvalidIntervals(String start, String end, String field) {
        var rejection = assertThrows(BookingService.Rejection.class,
                () -> service.book(1, 2, DATE, LocalTime.parse(start), LocalTime.parse(end)));
        assertEquals(field, rejection.field());
    }

    @Test
    void rejectsMissingMember() {
        var rejection = assertThrows(BookingService.Rejection.class,
                () -> service.book(1, 2, DATE, LocalTime.of(17, 0), LocalTime.of(18, 0)));
        assertEquals("memberId", rejection.field());
    }

    @Test
    void rejectsMissingRoom() {
        when(members.existsById(1L)).thenReturn(true);

        var rejection = assertThrows(BookingService.Rejection.class,
                () -> service.book(1, 2, DATE, LocalTime.of(17, 0), LocalTime.of(18, 0)));
        assertEquals("roomId", rejection.field());
    }
}
