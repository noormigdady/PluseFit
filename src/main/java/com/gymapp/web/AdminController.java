package com.gymapp.web;

import com.gymapp.domain.GymClass;
import com.gymapp.exception.BusinessException;
import com.gymapp.service.AttendanceReport;
import com.gymapp.service.BookingService;
import com.gymapp.service.ClassService;
import com.gymapp.service.MemberService;
import com.gymapp.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Admin and front-desk pages: classes (#11, #12), no-shows (#17), check-in (#18),
 * member unlock (#3) and the attendance report (#20).
 */
@Controller
public class AdminController {

    private final ClassService classService;
    private final BookingService bookingService;
    private final MemberService memberService;
    private final ReportService reportService;
    private final Clock clock;

    public AdminController(ClassService classService, BookingService bookingService, MemberService memberService,
                           ReportService reportService, Clock clock) {
        this.classService = classService;
        this.bookingService = bookingService;
        this.memberService = memberService;
        this.reportService = reportService;
        this.clock = clock;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        Map<Long, Long> booked = new HashMap<>();
        for (GymClass gymClass : classService.allClasses()) {
            booked.put(gymClass.getId(), bookingService.bookedCount(gymClass.getId()));
        }
        model.addAttribute("classes", classService.allClasses());
        model.addAttribute("upcoming", classService.upcomingClasses());
        model.addAttribute("booked", booked);
        model.addAttribute("trainers", classService.trainers());
        model.addAttribute("members", memberService.allMembers());
        model.addAttribute("now", LocalDateTime.now(clock));
        model.addAttribute("today", LocalDate.now(clock));
        return "admin";
    }

    @PostMapping("/admin/classes")
    public String createClass(@RequestParam(defaultValue = "") String name,
                              @RequestParam(defaultValue = "") String trainerId,
                              @RequestParam(defaultValue = "") String startTime,
                              @RequestParam(defaultValue = "") String capacity,
                              @RequestParam(defaultValue = "") String duration,
                              RedirectAttributes redirect) {
        try {
            GymClass created = classService.createClass(name, FormParser.toLong(trainerId),
                    FormParser.toDateTime(startTime), FormParser.toInt(capacity), FormParser.toInt(duration));
            redirect.addFlashAttribute("success", "Class \"" + created.getName() + "\" scheduled");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/classes/{id}/cancel")
    public String cancelClass(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            classService.cancelClass(id);
            redirect.addFlashAttribute("success", "Class cancelled");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/trainers")
    public String addTrainer(@RequestParam(defaultValue = "") String name, RedirectAttributes redirect) {
        try {
            classService.addTrainer(name);
            redirect.addFlashAttribute("success", "Trainer added");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/members/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            memberService.unlock(id);
            redirect.addFlashAttribute("success", "Account unlocked");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/no-shows")
    public String processNoShows(RedirectAttributes redirect) {
        int marked = bookingService.processNoShows();
        redirect.addFlashAttribute("success", marked + " booking(s) marked as no-show");
        return "redirect:/admin";
    }

    @PostMapping("/admin/checkin")
    public String frontDeskCheckIn(@RequestParam(defaultValue = "") String email,
                                   @RequestParam(defaultValue = "") String classId,
                                   RedirectAttributes redirect) {
        try {
            Long id = FormParser.toLong(classId);
            if (id == null) {
                throw new BusinessException("Please choose a class");
            }
            bookingService.checkInByEmail(email, id);
            redirect.addFlashAttribute("success", "Checked in " + email.trim());
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/admin/report")
    public String report(@RequestParam(required = false) String start,
                         @RequestParam(required = false) String end, Model model) {
        model.addAttribute("start", start);
        model.addAttribute("end", end);
        if (start != null || end != null) {
            try {
                AttendanceReport report = reportService.attendance(FormParser.toDate(start), FormParser.toDate(end));
                model.addAttribute("report", report);
            } catch (BusinessException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        return "report";
    }
}
