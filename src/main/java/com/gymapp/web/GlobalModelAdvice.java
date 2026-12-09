package com.gymapp.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Adds the logged-in user's name and role to every page (used by the navigation bar).
 */
@ControllerAdvice
public class GlobalModelAdvice {

    @ModelAttribute
    public void addUser(HttpSession session, Model model) {
        boolean loggedIn = SessionUser.isLoggedIn(session);
        model.addAttribute("loggedIn", loggedIn);
        model.addAttribute("isAdmin", SessionUser.isAdmin(session));
        model.addAttribute("userName", loggedIn ? session.getAttribute(SessionUser.USER_NAME) : null);
    }
}
