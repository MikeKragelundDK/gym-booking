package com.example.gym.web;

import com.example.gym.booking.Booking;
import com.example.gym.booking.BookingService;
import com.example.gym.directory.MemberRepository;
import com.example.gym.directory.Room;
import com.example.gym.directory.RoomRepository;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingController {
    private final Clock clock;
    private final BookingService bookings;
    private final RoomRepository rooms;
    private final MemberRepository members;

    public BookingController(Clock clock, BookingService bookings, RoomRepository rooms, MemberRepository members) {
        this.clock = clock;
        this.bookings = bookings;
        this.rooms = rooms;
        this.members = members;
    }

    @GetMapping("/")
    public String schedule(@RequestParam(required = false) LocalDate date, Model model) {
        LocalDate day = selectedDay(date);
        BookingForm form = new BookingForm();
        form.setDate(day);
        model.addAttribute("bookingForm", form);
        return render(day, model);
    }

    @PostMapping("/bookings")
    public String create(@Valid @ModelAttribute BookingForm bookingForm, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                bookings.book(bookingForm.getMemberId(), bookingForm.getRoomId(), bookingForm.getDate(),
                        LocalTime.parse(bookingForm.getStartTime()), LocalTime.parse(bookingForm.getEndTime()));
                return backTo(bookingForm.getDate(), "Booking confirmed.", redirect);
            } catch (BookingService.Rejection rejection) {
                if (rejection.field() == null) {
                    errors.reject("booking.duplicate", rejection.getMessage());
                } else {
                    errors.rejectValue(rejection.field(), "booking.invalid", rejection.getMessage());
                }
            }
        }
        return render(selectedDay(bookingForm.getDate()), model);
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancel(@PathVariable long id, @RequestParam(required = false) LocalDate date,
                         RedirectAttributes redirect) {
        Optional<LocalDate> cancelled = bookings.cancel(id);
        if (cancelled.isPresent()) {
            return backTo(cancelled.get(), "Booking cancelled.", redirect);
        }
        return backTo(selectedDay(date), "This booking is already gone.", redirect);
    }

    private LocalDate selectedDay(LocalDate date) {
        return date == null ? LocalDate.now(clock) : date;
    }

    private String backTo(LocalDate date, String notice, RedirectAttributes redirect) {
        redirect.addAttribute("date", date.toString());
        redirect.addFlashAttribute("notice", notice);
        return "redirect:/";
    }

    private String render(LocalDate day, Model model) {
        var byRoom = bookings.bookingsFor(day).stream()
                .collect(Collectors.groupingBy(booking -> booking.getRoom().getId()));
        var schedules = rooms.findAllByOrderByIdAsc().stream()
                .map(room -> new RoomSchedule(room, byRoom.getOrDefault(room.getId(), List.of())))
                .toList();
        model.addAttribute("day", day);
        model.addAttribute("previousDay", day.minusDays(1));
        model.addAttribute("nextDay", day.plusDays(1));
        model.addAttribute("schedules", schedules);
        model.addAttribute("members", members.findAllByOrderByDisplayNameAsc());
        return "schedule";
    }

    public record RoomSchedule(Room room, List<Booking> bookings) {}
}
