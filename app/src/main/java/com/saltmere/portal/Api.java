package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Api extends Base {
    Api(Store store, Visitors visitors) { super(store, visitors); }

    @GetMapping("/api")
    Object root() { return Map.of("service", "Saltmere portal", "versions", List.of("v1", "v2")); }

    @GetMapping("/api/v2")
    Object v2() { return Map.of("version", 2, "resources", List.of("session", "berths", "tides")); }

    @GetMapping("/api/v1")
    Object v1() { return Map.of("version", 1, "resources", List.of("session"), "note", "Kept for the older mobile app. New work should use version 2."); }

    private static Map<String, Object> describe(Map<String, Object> me) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("signed_in", me != null);
        if (me != null) for (String k : List.of("member_no", "first_name", "last_name", "email", "phone", "town", "role")) out.put(k, me.get(k));
        return out;
    }

    @GetMapping("/api/v2/session")
    Object session(HttpServletRequest req) { return describe(me(req)); }

    @GetMapping("/api/v2/berths")
    Object berths(@RequestParam(defaultValue = "0") String length, @RequestParam(defaultValue = "0") String beam) {
        double l = Double.parseDouble(length), b = Double.parseDouble(beam);
        return Map.of("berths", store.rows("SELECT code, pontoon, length_m, beam_m, depth_m, power, nightly FROM berths WHERE occupied = 0 AND length_m >= ? AND beam_m >= ? ORDER BY nightly, code", l, b));
    }

    @GetMapping("/api/v2/tides")
    Object tides(@RequestParam(required = false) String day) {
        LocalDate d = day == null ? LocalDate.now() : LocalDate.parse(day);
        return Map.of("day", d.toString(), "station", "saltmere", "turns", Tides.turns(d, 0));
    }

    @PostMapping("/api/v1/session")
    ResponseEntity<?> signIn(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest req) {
        Object email = body == null ? null : body.get("email"), password = body == null ? null : body.get("password");
        if (email == null) return ResponseEntity.badRequest().body(Map.of("error", "email is required"));
        Map<String, Object> who = store.row("SELECT * FROM members WHERE email = ? AND status = 'active'", String.valueOf(email).toLowerCase());
        if (who == null || password != null && !Text.digest(String.valueOf(password)).equals(who.get("password_digest")))
            return ResponseEntity.status(401).body(Map.of("error", "Email or password not recognised"));
        if (!"/my".equals(AccountPages.landing((String) who.get("role"))))
            return ResponseEntity.status(403).body(Map.of("error", "Office accounts sign in on the website"));
        visitor(req).memberId = ((Number) who.get("id")).longValue();
        return ResponseEntity.ok(describe(who));
    }

    @GetMapping("/status")
    Object status() { return Map.of("status", "up", "checks", List.of("database", "build", "config")); }

    @GetMapping("/status/database")
    Object database() { return Map.of("database", store.count("SELECT 1") == 1 ? "up" : "down"); }

    @GetMapping("/status/build")
    Object build() { return Map.of("version", "4.6.2", "released", "2026-11-30"); }

    @GetMapping("/status/config")
    ResponseEntity<?> config(HttpServletRequest req) {
        String from = Text.address(req);
        if (!from.startsWith("127.") && !from.equals("::1") && !from.equals("0:0:0:0:0:0:0:1") && !from.startsWith("10.20."))
            return ResponseEntity.status(403).body(Map.of("error", "Local addresses only", "address", from));
        return ResponseEntity.ok(Map.of("config", new TreeMap<>(System.getenv())));
    }
}
