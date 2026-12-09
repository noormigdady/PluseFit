package com.gymapp.web;

import com.gymapp.exception.BusinessException;
import com.gymapp.rules.GuestPassRules;
import com.gymapp.rules.PricingRules;
import com.gymapp.service.GuestPassService;
import com.gymapp.service.PersonalTrainingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Guest passes (Requirement #10) and personal training packages (Requirement #19).
 */
@Controller
public class ExtrasController {

    private final GuestPassService guestPassService;
    private final PersonalTrainingService personalTrainingService;

    public ExtrasController(GuestPassService guestPassService, PersonalTrainingService personalTrainingService) {
        this.guestPassService = guestPassService;
        this.personalTrainingService = personalTrainingService;
    }

    @GetMapping("/guests")
    public String guests(HttpSession session, Model model) {
        Long memberId = SessionUser.userId(session);
        model.addAttribute("used", guestPassService.usedThisMonth(memberId));
        model.addAttribute("limit", GuestPassRules.MAX_PER_MONTH);
        model.addAttribute("passes", guestPassService.history(memberId));
        return "guests";
    }

    @PostMapping("/guests")
    public String issueGuestPass(@RequestParam(defaultValue = "") String guestName,
                                 @RequestParam(defaultValue = "") String guestAge,
                                 HttpSession session, RedirectAttributes redirect) {
        try {
            guestPassService.issue(SessionUser.userId(session), guestName, FormParser.toInt(guestAge));
            redirect.addFlashAttribute("success", "Guest pass issued for " + guestName.trim() + " (valid today)");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/guests";
    }

    @GetMapping("/training")
    public String training(@RequestParam(required = false) String sessions, HttpSession session, Model model) {
        model.addAttribute("packages", personalTrainingService.history(SessionUser.userId(session)));
        model.addAttribute("sessionPrice", PricingRules.PT_SESSION_PRICE);
        Integer parsed = FormParser.toInt(sessions);
        if (parsed != null) {
            model.addAttribute("sessions", parsed);
            try {
                model.addAttribute("quote", personalTrainingService.quote(parsed));
            } catch (BusinessException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        return "training";
    }

    @PostMapping("/training")
    public String buyTraining(@RequestParam(defaultValue = "") String sessions,
                              HttpSession session, RedirectAttributes redirect) {
        try {
            var bought = personalTrainingService.buy(SessionUser.userId(session), FormParser.toInt(sessions));
            redirect.addFlashAttribute("success", "Bought " + bought.getSessions() + " sessions for "
                    + bought.getTotalPrice() + " JOD");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/training";
    }
}
