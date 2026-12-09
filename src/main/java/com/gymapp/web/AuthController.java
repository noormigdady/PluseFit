package com.gymapp.web;

import com.gymapp.domain.Member;
import com.gymapp.exception.BusinessException;
import com.gymapp.service.MemberService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final MemberService memberService;

    public AuthController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/")
    public String home(HttpSession session) {
        if (!SessionUser.isLoggedIn(session)) {
            return "redirect:/login";
        }
        return SessionUser.isAdmin(session) ? "redirect:/admin" : "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String password,
                        HttpSession session, RedirectAttributes redirect) {
        try {
            Member member = memberService.login(email, password);
            SessionUser.login(session, member);
            return member.isAdmin() ? "redirect:/admin" : "redirect:/dashboard";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("email", email);
            return "redirect:/login";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam(defaultValue = "") String fullName,
                           @RequestParam(defaultValue = "") String age,
                           @RequestParam(defaultValue = "") String email,
                           @RequestParam(defaultValue = "") String password,
                           Model model, RedirectAttributes redirect) {
        try {
            memberService.register(fullName, FormParser.toInt(age), email, password);
            redirect.addFlashAttribute("success", "Registration successful. Please log in.");
            return "redirect:/login";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("fullName", fullName);
            model.addAttribute("age", age);
            model.addAttribute("email", email);
            return "register";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
