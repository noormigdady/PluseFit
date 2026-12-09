package com.gymapp.web;

import com.gymapp.domain.Membership;
import com.gymapp.domain.PlanType;
import com.gymapp.exception.BusinessException;
import com.gymapp.rules.FreezeRules;
import com.gymapp.service.MembershipService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

@Controller
public class MembershipController {

    private final MembershipService membershipService;
    private final Clock clock;

    public MembershipController(MembershipService membershipService, Clock clock) {
        this.membershipService = membershipService;
        this.clock = clock;
    }

    @GetMapping("/membership")
    public String page(HttpSession session, Model model) {
        Long memberId = SessionUser.userId(session);
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("plans", PlanType.values());
        model.addAttribute("today", today);
        model.addAttribute("history", membershipService.history(memberId));
        model.addAttribute("current", membershipService.currentMembership(memberId).orElse(null));
        model.addAttribute("latest", membershipService.latestPaid(memberId).orElse(null));
        model.addAttribute("freezesUsed", membershipService.freezesUsedThisYear(memberId));
        model.addAttribute("maxFreezes", FreezeRules.MAX_FREEZES_PER_YEAR);
        return "membership";
    }

    @PostMapping("/membership/buy")
    public String buy(@RequestParam(defaultValue = "") String plan,
                      @RequestParam(defaultValue = "") String startDate,
                      HttpSession session, RedirectAttributes redirect) {
        try {
            Membership membership = membershipService.purchase(SessionUser.userId(session),
                    PlanType.fromString(plan), FormParser.toDate(startDate));
            return "redirect:/membership/pay/" + membership.getId();
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/membership";
        }
    }

    @PostMapping("/membership/renew")
    public String renew(@RequestParam(defaultValue = "") String plan,
                        HttpSession session, RedirectAttributes redirect) {
        try {
            Membership membership = membershipService.renew(SessionUser.userId(session), PlanType.fromString(plan));
            if (membership.getDiscountPercent() > 0) {
                redirect.addFlashAttribute("success",
                        "Loyalty discount of " + membership.getDiscountPercent() + "% applied");
            }
            return "redirect:/membership/pay/" + membership.getId();
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/membership";
        }
    }

    @GetMapping("/membership/pay/{id}")
    public String payPage(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("membership", membershipService.getForMember(SessionUser.userId(session), id));
            return "pay";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/membership";
        }
    }

    @PostMapping("/membership/pay/{id}")
    public String pay(@PathVariable Long id,
                      @RequestParam(defaultValue = "") String cardNumber,
                      @RequestParam(defaultValue = "") String cardExpiry,
                      @RequestParam(defaultValue = "") String amount,
                      HttpSession session, RedirectAttributes redirect) {
        try {
            membershipService.pay(SessionUser.userId(session), id, cardNumber,
                    FormParser.toYearMonth(cardExpiry), FormParser.toDecimal(amount));
            redirect.addFlashAttribute("success", "Payment successful. Your membership is confirmed.");
            return "redirect:/dashboard";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/membership/pay/" + id;
        }
    }

    @PostMapping("/membership/freeze")
    public String freeze(@RequestParam(defaultValue = "") String days,
                         HttpSession session, RedirectAttributes redirect) {
        try {
            Integer parsed = FormParser.toInt(days);
            Membership membership = membershipService.freeze(SessionUser.userId(session),
                    parsed == null ? 0 : parsed);
            redirect.addFlashAttribute("success", "Membership frozen until " + membership.getFrozenUntil()
                    + ". New expiry date: " + membership.getExpiryDate());
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/membership";
    }
}
