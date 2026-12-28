package com.saltmere.portal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Attaches the visitor, applies page rules and response headers. */
@Component
@Order(10)
public class Gatekeeper extends OncePerRequestFilter {
    private static final Set<String> STAFF = Set.of("office", "master");
    private final Visitors visitors;
    private final Store store;

    Gatekeeper(Visitors visitors, Store store) { this.visitors = visitors; this.store = store; }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String path = req.getServletPath() + (req.getPathInfo() == null ? "" : req.getPathInfo());
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("Referrer-Policy", "same-origin");
        if (req.getQueryString() == null || !req.getQueryString().contains("embed=1")) res.setHeader("X-Frame-Options", "SAMEORIGIN");
        if (path.startsWith("/assets/") || path.startsWith("/media/")) { chain.doFilter(req, res); return; }
        if (path.startsWith("/api/v2/")) cors(req, res);

        Visitor v = visitors.load(req, res);
        Map<String, Object> me = store.member(v.memberId);
        req.setAttribute("visitor", v);
        req.setAttribute("me", me);
        res.setHeader("Cache-Control", "no-store");

        boolean my = path.equals("/my") || path.startsWith("/my/");
        boolean office = path.equals("/office") || path.startsWith("/office/");
        if ((my || office) && me == null) {
            res.sendRedirect("/login?next=" + path);
            return;
        }
        if (office && !allowed((String) me.get("role"), path)) { res.sendError(403); return; }
        chain.doFilter(req, res);
    }

    private boolean allowed(String role, String path) {
        if ("master".equals(role)) return true;
        if (path.startsWith("/office/members") || path.startsWith("/office/enquiries")) return false;
        if (STAFF.contains(role)) return true;
        return "display".equals(role) && (path.equals("/office") || path.equals("/office/") || path.equals("/office/board"));
    }

    private void cors(HttpServletRequest req, HttpServletResponse res) {
        String origin = req.getHeader("Origin");
        boolean ours = origin != null && origin.toLowerCase().endsWith("saltmere.example");
        res.setHeader("Access-Control-Allow-Origin", ours ? origin : "https://www.saltmere.example");
        res.setHeader("Access-Control-Allow-Credentials", "true");
        res.addHeader("Vary", "Origin");
    }
}
