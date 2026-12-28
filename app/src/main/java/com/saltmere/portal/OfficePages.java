package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class OfficePages extends Base {
    private static final String BOOKINGS = "SELECT k.*, b.code, m.first_name, m.last_name, m.email, m.member_no, t.name AS boat, t.length_m, t.insurance FROM bookings k JOIN berths b ON b.id = k.berth_id JOIN members m ON m.id = k.member_id LEFT JOIN boats t ON t.member_id = m.id ";

    OfficePages(Store store, Visitors visitors) { super(store, visitors); }

    @GetMapping("/office")
    String overview(HttpServletRequest req, Model m) {
        if ("display".equals(me(req).get("role"))) return "redirect:/office/board";
        m.addAttribute("waiting", store.count("SELECT COUNT(*) FROM bookings WHERE status = 'requested'"));
        m.addAttribute("free", store.count("SELECT COUNT(*) FROM berths WHERE occupied = 0"));
        m.addAttribute("total", store.count("SELECT COUNT(*) FROM berths"));
        m.addAttribute("today", store.count("SELECT COUNT(*) FROM bookings WHERE arrive = CURDATE() AND status = 'confirmed'"));
        m.addAttribute("incidentCount", store.count("SELECT COUNT(*) FROM incidents WHERE happened_at > NOW() - INTERVAL 7 DAY"));
        m.addAttribute("bookings", store.rows(BOOKINGS + "WHERE k.status = 'requested' ORDER BY k.arrive LIMIT 6"));
        return "office/home";
    }

    @GetMapping("/office/board")
    String board(Model m) {
        m.addAttribute("bookings", store.rows(BOOKINGS + "WHERE k.depart >= CURDATE() AND k.arrive <= CURDATE() + INTERVAL 7 DAY AND k.status IN ('confirmed','requested') ORDER BY k.arrive"));
        return "office/board";
    }

    @GetMapping("/office/bookings")
    String bookings(Model m) {
        m.addAttribute("bookings", store.rows(BOOKINGS + "ORDER BY k.arrive DESC LIMIT 100"));
        return "office/bookings";
    }

    @PostMapping("/office/bookings/{id}")
    String decide(@PathVariable long id, @RequestParam String status, HttpServletRequest req) {
        form(req);
        if (List.of("confirmed", "cancelled").contains(status)) {
            Map<String, Object> b = found(store.row(BOOKINGS + "WHERE k.id = ?", id));
            store.run("UPDATE bookings SET status = ? WHERE id = ?", status, id);
            store.message(b.get("member_id"), "Your booking " + b.get("ref") + " is " + status, "Berth " + b.get("code") + ", arriving " + b.get("arrive") + ".");
            visitor(req).say("good", b.get("ref") + " is now " + status + ".");
        }
        return "redirect:/office/bookings";
    }

    @GetMapping("/office/incidents")
    String incidents(Model m) {
        List<Map<String, Object>> list = store.rows("SELECT * FROM incidents ORDER BY id DESC LIMIT 100");
        for (Map<String, Object> i : list) {
            i.put("ref", String.format("IN-%06d", ((Number) i.get("id")).longValue()));
            i.put("caller", String.valueOf(i.get("address")).replaceAll("(?i)<\\s*/?\\s*script", "").replaceAll("(?i)alert", ""));
        }
        m.addAttribute("incidents", list);
        return "office/incidents";
    }

    @GetMapping("/office/enquiries")
    String enquiries(Model m) {
        m.addAttribute("enquiries", store.rows("SELECT * FROM enquiries ORDER BY handled, id DESC LIMIT 100"));
        return "office/enquiries";
    }

    @PostMapping("/office/enquiries/{id}")
    String handled(@PathVariable long id, HttpServletRequest req) {
        form(req);
        store.run("UPDATE enquiries SET handled = 1 WHERE id = ?", id);
        visitor(req).say("good", "Enquiry closed.");
        return "redirect:/office/enquiries";
    }

    @GetMapping("/office/members")
    String members(Model m) {
        m.addAttribute("members", store.rows("SELECT m.id, m.member_no, m.email, m.first_name, m.last_name, m.phone, m.town, m.role, m.status, b.name AS boat, b.insurance, b.tariff FROM members m LEFT JOIN boats b ON b.member_id = m.id ORDER BY m.id"));
        return "office/members";
    }

    @PostMapping("/office/members/{id}")
    String update(@PathVariable long id, @RequestParam String action, HttpServletRequest req) {
        form(req);
        switch (action) {
            case "verify" -> store.run("UPDATE boats SET insurance = 'verified' WHERE member_id = ?", id);
            case "suspend" -> store.run("UPDATE members SET status = 'suspended' WHERE id = ? AND role <> 'master'", id);
            case "restore" -> store.run("UPDATE members SET status = 'active' WHERE id = ?", id);
            default -> { return "redirect:/office/members"; }
        }
        visitor(req).say("good", "Member record updated.");
        return "redirect:/office/members";
    }
}
