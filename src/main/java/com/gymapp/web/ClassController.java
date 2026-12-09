package com.gymapp.web;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.exception.BusinessException;
import com.gymapp.exception.ClassFullException;
import com.gymapp.service.BookingService;
import com.gymapp.service.ClassService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Member timetable: booking, waitlist, cancellation and check-in (Requirements #13–#16, #18).
 */
@Controller
public class ClassController {

    /** One line of the timetable. */
    public record ClassRow(GymClass gymClass, long booked, long waitlist, BookingStatus myStatus, boolean full) {
    }

    private final ClassService classService;
    private final BookingService bookingService;
    private final Clock clock;

    public ClassController(ClassService classService, BookingService bookingService, Clock clock) {
        this.classService = classService;
        this.bookingService = bookingService;
        this.clock = clock;
    }

    @GetMapping("/classes")
    public String timetable(HttpSession session, Model model) {
        Long memberId = SessionUser.userId(session);
        Map<Long, BookingStatus> myStatus = new HashMap<>();
        for (Booking booking : bookingService.memberBookings(memberId)) {
            if (booking.getStatus() != BookingStatus.CANCELLED) {
                myStatus.put(booking.getGymClass().getId(), booking.getStatus());
            }
        }
        List<ClassRow> rows = new ArrayList<>();
        for (GymClass gymClass : classService.upcomingClasses()) {
            long booked = bookingService.bookedCount(gymClass.getId());
            rows.add(new ClassRow(gymClass, booked, bookingService.waitlistCount(gymClass.getId()),
                    myStatus.get(gymClass.getId()), booked >= gymClass.getCapacity()));
        }
        model.addAttribute("rows", rows);
        model.addAttribute("now", LocalDateTime.now(clock));
        return "classes";
    }

    @PostMapping("/classes/{id}/book")
    public String book(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            bookingService.book(SessionUser.userId(session), id);
            redirect.addFlashAttribute("success", "Booking confirmed");
        } catch (ClassFullException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("waitlistClassId", id);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/classes";
    }

    @PostMapping("/classes/{id}/waitlist")
    public String joinWaitlist(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            int position = bookingService.joinWaitlist(SessionUser.userId(session), id);
            redirect.addFlashAttribute("success", "Added to the waitlist at position " + position);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/classes";
    }

    @PostMapping("/classes/{id}/checkin")
    public String checkIn(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            bookingService.checkIn(SessionUser.userId(session), id);
            redirect.addFlashAttribute("success", "Checked in. Enjoy your class!");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/dashboard";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancel(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            BigDecimal fee = bookingService.cancel(SessionUser.userId(session), id);
            redirect.addFlashAttribute("success", fee.signum() == 0
                    ? "Booking cancelled. No fee charged."
                    : "Booking cancelled. Late-cancellation fee: " + fee + " JOD");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/dashboard";
    }
}
