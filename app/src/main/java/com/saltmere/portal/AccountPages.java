package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AccountPages extends Base {
    private static final int LIMIT = 5;
    private static final long WINDOW = 10 * 60_000L;
    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    AccountPages(Store store, Visitors visitors) { super(store, visitors); }

    private boolean blocked(String address) {
        Deque<Long> q = failures.get(address);
        if (q == null) return false;
        synchronized (q) {
            while (!q.isEmpty() && System.currentTimeMillis() - q.peekFirst() > WINDOW) q.pollFirst();
            return q.size() >= LIMIT;
        }
    }

    private void failed(String address) {
        if (failures.size() > 50000) failures.clear();
        Deque<Long> q = failures.computeIfAbsent(address, k -> new ArrayDeque<>());
        synchronized (q) { q.addLast(System.currentTimeMillis()); }
    }

    static String landing(String role) { return "member".equals(role) || "crew".equals(role) || "co-owner".equals(role) ? "/my" : "/office"; }

    @GetMapping("/login")
    String login(@RequestParam(required = false) String next, HttpServletRequest req, Model m) {
        if (me(req) != null) return "redirect:" + landing((String) me(req).get("role"));
        m.addAttribute("next", Text.localPath(next, ""));
        return "login";
    }

    @PostMapping("/login")
    String signIn(@RequestParam String email, @RequestParam String password, @RequestParam(required = false) String next, HttpServletRequest req, Model m, HttpServletResponse res) {
        form(req);
        String address = Text.address(req);
        m.addAttribute("next", Text.localPath(next, ""));
        m.addAttribute("email", email);
        if (blocked(address)) {
            res.setStatus(429);
            m.addAttribute("problem", "Too many attempts. Please wait ten minutes and try again.");
            return "login";
        }
        Map<String, Object> who = store.row("SELECT * FROM members WHERE email = ? AND status = 'active'", Text.trim(email, 120).toLowerCase());
        boolean ok = who != null && Text.digest(password).equals(who.get("password_digest"));
        String agent = req.getHeader("User-Agent");
        store.run("INSERT INTO signins (email,address,agent,ok,at) VALUES (?,?,?,?,NOW())", Text.trim(email, 120), address, agent == null ? "" : agent, ok ? 1 : 0);
        if (!ok) {
            failed(address);
            res.setStatus(401);
            m.addAttribute("problem", "That email and password don't match an active account.");
            return "login";
        }
        failures.remove(address);
        visitor(req).memberId = ((Number) who.get("id")).longValue();
        return "redirect:" + Text.localPath(next, landing((String) who.get("role")));
    }

    @PostMapping("/logout")
    String logout(HttpServletRequest req, HttpServletResponse res) {
        form(req);
        visitors.end(visitor(req), res);
        return "redirect:/";
    }

    private Map<String, Object> invite(String token) {
        return token == null ? null : store.row("SELECT i.*, m.first_name AS from_first, m.last_name AS from_last FROM crew_invites i JOIN members m ON m.id = i.member_id WHERE i.token = ? AND i.used = 0", token);
    }

    @GetMapping("/register")
    String register(@RequestParam(required = false) String invite, Model m) {
        m.addAttribute("invite", invite(invite));
        m.addAttribute("staleInvite", invite != null && invite(invite) == null);
        return "register";
    }

    @PostMapping("/register")
    String create(@RequestParam String first_name, @RequestParam String last_name, @RequestParam String email, @RequestParam String password,
                  @RequestParam(required = false) String invite, HttpServletRequest req, Model m) {
        form(req);
        Map<String, Object> inv = invite(invite);
        String mail = Text.trim(email, 120).toLowerCase(), problem = null;
        if (first_name.isBlank() || last_name.isBlank()) problem = "Please enter your first and last name.";
        else if (!mail.matches("[^@\\s<>\"']+@[^@\\s<>\"']+\\.[^@\\s<>\"']+")) problem = "Please enter a valid email address.";
        else if (password.length() < 8) problem = "Please choose a password of at least eight characters.";
        else if (store.count("SELECT COUNT(*) FROM members WHERE email = ?", mail) > 0) problem = "We couldn't create an account with those details. If you already have one, sign in instead.";
        if (problem != null) {
            m.addAttribute("problem", problem);
            m.addAttribute("invite", inv);
            m.addAttribute("staleInvite", false);
            return "register";
        }
        String role = inv == null ? "member" : (String) inv.get("role");
        store.run("INSERT INTO members (email,password_digest,first_name,last_name,role,created_at) VALUES (?,?,?,?,?,NOW())", mail, Text.digest(password), Text.trim(first_name, 60), Text.trim(last_name, 60), role);
        long id = store.count("SELECT id FROM members WHERE email = ?", mail);
        store.run("UPDATE members SET member_no = ? WHERE id = ?", "SM-" + (2100 + id), id);
        if (inv != null) store.run("UPDATE crew_invites SET used = 1 WHERE id = ?", inv.get("id"));
        store.message(id, "Welcome to Saltmere Marina", "Hello " + Text.trim(first_name, 60) + ",\n\nYour account is ready. Add your boat details first so we can find a berth that fits.\n\nSaltmere Harbour Office");
        visitor(req).memberId = id;
        visitor(req).say("good", "Your account is ready.");
        return "redirect:" + landing(role);
    }

    @GetMapping("/recover")
    String recover() { return "recover"; }

    @PostMapping("/recover")
    String recoverStart(@RequestParam String email, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        v.recoverEmail = Text.trim(email, 120).toLowerCase();
        v.recoverCode = String.format("%06d", visitors.number(1_000_000));
        v.recoverTries = 0;
        Map<String, Object> who = recoverable(v.recoverEmail);
        if (who != null) store.message(who.get("id"), "Your password reset code", "Your code is " + v.recoverCode + ".\n\nIt works in the browser where you asked for it. If you did not ask for a reset, you can ignore this message.");
        return "redirect:/recover/code";
    }

    private Map<String, Object> recoverable(String email) {
        return store.row("SELECT * FROM members WHERE email = ? AND status = 'active' AND role NOT IN ('master','display')", email);
    }

    @GetMapping("/recover/code")
    String code(HttpServletRequest req, Model m) {
        if (visitor(req).recoverEmail == null) return "redirect:/recover";
        m.addAttribute("recoverEmail", visitor(req).recoverEmail);
        return "recover-code";
    }

    @PostMapping("/recover/code")
    String codeCheck(@RequestParam String code, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        if (v.recoverCode == null) return "redirect:/recover";
        if (++v.recoverTries > 5) {
            v.recoverCode = null;
            v.recoverEmail = null;
            v.say("bad", "Too many wrong codes. Please ask for a new one.");
            return "redirect:/recover";
        }
        if (!v.recoverCode.equals(code.strip()) || recoverable(v.recoverEmail) == null) {
            v.say("bad", "That code isn't right. Please check it and try again.");
            return "redirect:/recover/code";
        }
        v.recoverVerified = true;
        return "redirect:/recover/new";
    }

    @GetMapping("/recover/new")
    String fresh(HttpServletRequest req, Model m) {
        Visitor v = visitor(req);
        if (!v.recoverVerified || v.recoverEmail == null) return "redirect:/recover";
        m.addAttribute("recoverEmail", v.recoverEmail);
        return "recover-new";
    }

    @PostMapping("/recover/new")
    String save(@RequestParam String password, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        if (!v.recoverVerified || v.recoverEmail == null) return "redirect:/recover";
        if (password.length() < 8) {
            v.say("bad", "Please choose a password of at least eight characters.");
            return "redirect:/recover/new";
        }
        Map<String, Object> who = recoverable(v.recoverEmail);
        if (who != null) store.run("UPDATE members SET password_digest = ? WHERE id = ?", Text.digest(password), who.get("id"));
        v.recoverVerified = false;
        v.recoverEmail = null;
        v.recoverCode = null;
        v.say("good", "Your password has been changed. You can sign in now.");
        return "redirect:/login";
    }
}
