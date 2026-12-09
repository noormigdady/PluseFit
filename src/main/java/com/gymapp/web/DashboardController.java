package com.gymapp.web;

import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.rules.GuestPassRules;
import com.gymapp.service.BookingService;
import com.gymapp.service.GuestPassService;
import com.gymapp.service.MemberService;
import com.gymapp.service.MembershipService;
import com.gymapp.service.NotificationService;
import com.gymapp.service.PersonalTrainingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Controller
public class DashboardController {

    private final MemberService memberService;
    private final MembershipService membershipService;
    private final BookingService bookingService;
    private final GuestPassService guestPassService;
    private final PersonalTrainingService personalTrainingService;
    private final NotificationService notificationService;
    private final Clock clock;

    public DashboardController(MemberService memberService, MembershipService membershipService,
                               BookingService bookingService, GuestPassService guestPassService,
                               PersonalTrainingService personalTrainingService,
                               NotificationService notificationService, Clock clock) {
        this.memberService = memberService;
        this.membershipService = membershipService;
        this.bookingService = bookingService;
        this.guestPassService = guestPassService;
        this.personalTrainingService = personalTrainingService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Long memberId = SessionUser.userId(session);
        Member member = memberService.getMember(memberId);
        LocalDate today = LocalDate.now(clock);
        Optional<Membership> current = membershipService.currentMembership(memberId);

        model.addAttribute("member", member);
        model.addAttribute("today", today);
        model.addAttribute("now", LocalDateTime.now(clock));
        model.addAttribute("current", current.orElse(null));
        model.addAttribute("currentState", current.map(m -> m.stateOn(today)).orElse(null));
        model.addAttribute("latest", membershipService.latestPaid(memberId).orElse(null));
        model.addAttribute("blocked", member.getBlockedUntil() != null && today.isBefore(member.getBlockedUntil()));
        model.addAttribute("bookings", bookingService.memberBookings(memberId));
        model.addAttribute("notifications", notificationService.recent(memberId));
        model.addAttribute("guestPassesUsed", guestPassService.usedThisMonth(memberId));
        model.addAttribute("guestPassLimit", GuestPassRules.MAX_PER_MONTH);
        model.addAttribute("ptPackages", personalTrainingService.history(memberId));
        return "dashboard";
    }
}
