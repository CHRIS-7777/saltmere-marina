package com.saltmere.portal;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

final class Text {
    static String cookie(HttpServletRequest req, String name) {
        if (req.getCookies() == null) return null;
        for (Cookie c : req.getCookies()) if (c.getName().equals(name)) return c.getValue();
        return null;
    }

    static String decoded(String v) {
        try { return v == null ? null : URLDecoder.decode(v, StandardCharsets.UTF_8); }
        catch (IllegalArgumentException e) { return null; }
    }

    static String digest(String v) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    static String token(String ref) { return Base64.getUrlEncoder().withoutPadding().encodeToString(ref.getBytes(StandardCharsets.UTF_8)); }

    static String untoken(String t) {
        try { return new String(Base64.getUrlDecoder().decode(t), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException e) { return ""; }
    }

    static String trim(String v, int max) {
        if (v == null) return "";
        v = v.strip();
        return v.length() > max ? v.substring(0, max) : v;
    }

    /** Address of the caller; the portal normally sits behind the harbour's reverse proxy. */
    static String address(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        return fwd == null || fwd.isBlank() ? req.getRemoteAddr() : trim(fwd.split(",")[0], 45);
    }

    static String localPath(String next, String fallback) {
        return next != null && next.matches("/[A-Za-z0-9][A-Za-z0-9/_\\-?=&.]*|/") ? next : fallback;
    }

    private Text() {}
}
