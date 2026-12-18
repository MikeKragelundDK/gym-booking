package com.example.gym.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.gym.directory.MemberRepository;
import com.example.gym.directory.RoomRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
    "spring.datasource.url=${GYM_TEST_DATASOURCE_URL}",
    "spring.datasource.username=${GYM_TEST_DATASOURCE_USERNAME}",
    "spring.datasource.password=${GYM_TEST_DATASOURCE_PASSWORD}"
})
@Transactional
class BookingIntegrationTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 18);
    private static final LocalTime START = LocalTime.of(17, 0);
    private static final LocalTime END = LocalTime.of(18, 0);

    @Autowired BookingService service;
    @Autowired BookingRepository bookings;
    @Autowired RoomRepository rooms;
    @Autowired MemberRepository members;
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext context;

    private MockMvc mvc;
    private long memberId;
    private long strengthId;
    private long cardioId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var roomList = rooms.findAllByOrderByIdAsc();
        strengthId = roomList.get(0).getId();
        cardioId = roomList.get(1).getId();
        memberId = members.findAllByOrderByDisplayNameAsc().getFirst().getId();
    }

    @Test
    void migratesAndSeedsTheDatabase() {
        assertThat(jdbc.queryForList(
                "select version from flyway_schema_history where success order by installed_rank", String.class))
                .containsExactly("1", "2");
        assertThat(rooms.findAllByOrderByIdAsc()).extracting("name").containsExactly("Strength", "Cardio");
        assertThat(rooms.findAll()).extracting("capacity").containsOnly(4);
        assertThat(members.findAll()).extracting("displayName").hasSize(20).doesNotHaveDuplicates();
        assertThat(bookings.count()).isZero();
    }

    @Test
    void sortsBookingsByTimeAndFiltersByDayWithRoomAssignments() {
        service.book(memberId, strengthId, DAY, START, END);
        service.book(memberId, cardioId, DAY, START.minusMinutes(15), END);
        service.book(memberId, cardioId, DAY.plusDays(1), START, END);

        var schedule = service.bookingsFor(DAY);
        assertThat(schedule).extracting(Booking::getStartTime).containsExactly(START.minusMinutes(15), START);
        assertThat(schedule).extracting(booking -> booking.getRoom().getId()).containsExactly(cardioId, strengthId);
        assertThat(service.bookingsFor(DAY.plusDays(1))).hasSize(1);
        assertThat(service.bookingsFor(DAY.minusDays(1))).isEmpty();
    }

    @Test
    void rejectsAnExactDuplicate() {
        service.book(memberId, strengthId, DAY, START, END);
        assertThatThrownBy(() -> service.book(memberId, strengthId, DAY, START, END))
                .isInstanceOf(BookingService.Rejection.class)
                .hasMessage("This booking already exists.");
    }

    @Test
    void redirectsAfterCreatingAndCancellingAndHandlesMissingBooking() throws Exception {
        mvc.perform(post("/bookings").param("memberId", "" + memberId).param("roomId", "" + strengthId)
                        .param("date", DAY.toString()).param("startTime", "17:00").param("endTime", "18:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?date=" + DAY))
                .andExpect(flash().attribute("notice", "Booking confirmed."));

        long id = service.bookingsFor(DAY).getFirst().getId();
        mvc.perform(get("/").param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/bookings/" + id + "/cancel")));

        mvc.perform(post("/bookings/{id}/cancel", id))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?date=" + DAY))
                .andExpect(flash().attribute("notice", "Booking cancelled."));
        assertThat(service.bookingsFor(DAY)).isEmpty();

        mvc.perform(post("/bookings/{id}/cancel", id).param("date", DAY.toString()))
                .andExpect(redirectedUrl("/?date=" + DAY))
                .andExpect(flash().attribute("notice", "This booking is already gone."));
    }

    @Test
    void showsFormErrorsAndPreservesEnteredTimes() throws Exception {
        mvc.perform(post("/bookings").param("memberId", "" + memberId).param("roomId", "" + cardioId)
                        .param("date", DAY.toString()).param("startTime", "bad").param("endTime", "18:00"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("bookingForm", "startTime"))
                .andExpect(content().string(containsString("Enter a start time in HH:MM format.")))
                .andExpect(content().string(containsString("value=\"bad\"")))
                .andExpect(content().string(containsString("value=\"18:00\"")));
        assertThat(service.bookingsFor(DAY)).isEmpty();
    }
}
