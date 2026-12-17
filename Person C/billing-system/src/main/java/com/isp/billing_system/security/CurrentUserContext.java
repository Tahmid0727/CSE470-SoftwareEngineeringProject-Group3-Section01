package com.isp.billing_system.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@Component
@ControllerAdvice
public class CurrentUserContext {

    public static final String SESSION_ROLE = "ACTIVE_ROLE";
    public static final String SESSION_CUSTOMER_ID = "ACTIVE_CUSTOMER_ID";
    public static final String SESSION_USER_NAME = "ACTIVE_USER_NAME";

    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_ADMIN = "ADMIN";

    public String getRole(HttpSession session) {
        Object role = session.getAttribute(SESSION_ROLE);
        if (role == null) {
            // Default to Customer #1 on first visit so pages never crash
            session.setAttribute(SESSION_ROLE, ROLE_CUSTOMER);
            session.setAttribute(SESSION_CUSTOMER_ID, 1L);
            session.setAttribute(SESSION_USER_NAME, "Customer #1 (Arif Rahman)");
            return ROLE_CUSTOMER;
        }
        return role.toString();
    }

    public boolean isAdmin(HttpSession session) {
        return ROLE_ADMIN.equals(getRole(session));
    }

    public boolean isCustomer(HttpSession session) {
        return ROLE_CUSTOMER.equals(getRole(session));
    }

    public Long getCustomerId(HttpSession session) {
        getRole(session); // ensure defaults are initialized
        Object id = session.getAttribute(SESSION_CUSTOMER_ID);
        return (id instanceof Long) ? (Long) id : 1L;
    }

    public String getUserName(HttpSession session) {
        getRole(session);
        Object name = session.getAttribute(SESSION_USER_NAME);
        return name != null ? name.toString() : "Customer #1";
    }

    public void loginAsCustomer(HttpSession session, Long customerId, String displayName) {
        session.setAttribute(SESSION_ROLE, ROLE_CUSTOMER);
        session.setAttribute(SESSION_CUSTOMER_ID, customerId);
        session.setAttribute(SESSION_USER_NAME, displayName);
    }

    public void loginAsAdmin(HttpSession session, String adminName) {
        session.setAttribute(SESSION_ROLE, ROLE_ADMIN);
        session.removeAttribute(SESSION_CUSTOMER_ID);
        session.setAttribute(SESSION_USER_NAME, adminName);
    }

    // Makes currentRole, currentCustomerId, currentUserName, and isAdmin available in ALL Thymeleaf templates
    @ModelAttribute("currentRole")
    public String populateRole(HttpSession session) {
        return getRole(session);
    }

    @ModelAttribute("isAdmin")
    public boolean populateIsAdmin(HttpSession session) {
        return isAdmin(session);
    }

    @ModelAttribute("currentCustomerId")
    public Long populateCustomerId(HttpSession session) {
        return getCustomerId(session);
    }

    @ModelAttribute("currentUserName")
    public String populateUserName(HttpSession session) {
        return getUserName(session);
    }
}