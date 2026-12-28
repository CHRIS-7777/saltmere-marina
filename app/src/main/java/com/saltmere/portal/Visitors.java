package com.saltmere.portal;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class Visitors {
    static final String COOKIE = "sm_session";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9-]{12,64}");
    private static final long IDLE = 8 * 3600_000L;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Visitor> active = new ConcurrentHashMap<>();
    private final Set<String> formTokens = ConcurrentHashMap.newKeySet();

    Visitor load(HttpServletRequest req, HttpServletResponse res) {
        String id = Text.cookie(req, COOKIE);
        Visitor v = id == null ? null : active.get(id);
        if (v != null && System.currentTimeMillis() - v.touched > IDLE) { forget(v); v = null; }
        if (v == null) {
            boolean known = id != null && ID.matcher(id).matches();
            v = create(known ? id : random(20));
            if (!known) send(res, v.id);
        }
        v.touched = System.currentTimeMillis();
        return v;
    }

    private Visitor create(String id) {
        if (active.size() > 20000) active.values().removeIf(x -> x.memberId == null && drop(x));
        Visitor v = new Visitor(id, random(16));
        active.put(id, v);
        formTokens.add(v.formToken);
        return v;
    }

    private boolean drop(Visitor v) { formTokens.remove(v.formToken); return true; }

    boolean validForm(String token) { return token != null && formTokens.contains(token); }

    void forget(Visitor v) { active.remove(v.id); drop(v); }

    void end(Visitor v, HttpServletResponse res) { forget(v); send(res, create(random(20)).id); }

    private void send(HttpServletResponse res, String id) {
        Cookie c = new Cookie(COOKIE, id);
        c.setPath("/");
        res.addCookie(c);
    }

    String random(int bytes) { byte[] b = new byte[bytes]; random.nextBytes(b); return HexFormat.of().formatHex(b); }

    int number(int bound) { return random.nextInt(bound); }
}
