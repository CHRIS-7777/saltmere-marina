package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

abstract class Base {
    static final class FormExpired extends RuntimeException {}

    final Store store;
    final Visitors visitors;

    Base(Store store, Visitors visitors) { this.store = store; this.visitors = visitors; }

    static Visitor visitor(HttpServletRequest req) { return (Visitor) req.getAttribute("visitor"); }

    @SuppressWarnings("unchecked")
    static Map<String, Object> me(HttpServletRequest req) { return (Map<String, Object>) req.getAttribute("me"); }

    static Object myId(HttpServletRequest req) { return me(req).get("id"); }

    void form(HttpServletRequest req) {
        if (!visitors.validForm(req.getParameter("form_token"))) throw new FormExpired();
    }

    static <T> T found(T v) {
        if (v == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return v;
    }
}
