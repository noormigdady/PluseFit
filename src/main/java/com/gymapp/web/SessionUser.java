package com.gymapp.web;

import com.gymapp.domain.Member;
import jakarta.servlet.http.HttpSession;

/**
 * Keeps the logged-in user's id, name and role in the HTTP session.
 */
public final class SessionUser {

    public static final String USER_ID = "userId";
    public static final String USER_NAME = "userName";
    public static final String IS_ADMIN = "isAdmin";

    private SessionUser() {
    }

    public static void login(HttpSession session, Member member) {
        session.setAttribute(USER_ID, member.getId());
        session.setAttribute(USER_NAME, member.getFullName());
        session.setAttribute(IS_ADMIN, member.isAdmin());
    }

    public static boolean isLoggedIn(HttpSession session) {
        return session != null && session.getAttribute(USER_ID) != null;
    }

    public static boolean isAdmin(HttpSession session) {
        return session != null && Boolean.TRUE.equals(session.getAttribute(IS_ADMIN));
    }

    public static Long userId(HttpSession session) {
        return (Long) session.getAttribute(USER_ID);
    }
}
