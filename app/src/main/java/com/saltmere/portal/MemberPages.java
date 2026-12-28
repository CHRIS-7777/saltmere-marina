package com.saltmere.portal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class MemberPages extends Base {
    private static final Set<String> KINDS = Set.of("Sailing yacht", "Motor cruiser", "Dutch barge", "Day boat", "Workboat");
    private static final Pattern SHELL = Pattern.compile("\\$\\(([^()`]*)\\)|`([^`]*)`");
    private static final Pattern SAFE = Pattern.compile("(id|whoami|pwd|uname)( -[a-z]{1,3})?");
    private final ObjectMapper json = new ObjectMapper();

    MemberPages(Store store, Visitors visitors) { super(store, visitors); }

    private Map<String, Object> boat(HttpServletRequest req) { return store.row("SELECT * FROM boats WHERE member_id = ?", myId(req)); }

    @GetMapping("/my")
    String home(HttpServletRequest req, Model m) {
        m.addAttribute("boat", boat(req));
        m.addAttribute("bookings", bookings(req, 3));
        m.addAttribute("messages", store.rows("SELECT * FROM messages WHERE member_id = ? ORDER BY id DESC LIMIT 3", myId(req)));
        m.addAttribute("passes", store.count("SELECT COUNT(*) FROM passes WHERE member_id = ? AND valid_on >= CURDATE()", myId(req)));
        return "my/home";
    }

    private List<Map<String, Object>> bookings(HttpServletRequest req, int limit) {
        return store.rows("SELECT k.*, b.code FROM bookings k JOIN berths b ON b.id = k.berth_id WHERE k.member_id = ? ORDER BY k.arrive DESC LIMIT " + limit, myId(req));
    }

    @GetMapping("/my/bookings")
    String bookingList(HttpServletRequest req, Model m, @RequestParam(required = false) String berth) {
        m.addAttribute("bookings", bookings(req, 50));
        m.addAttribute("boat", boat(req));
        m.addAttribute("berth", berth);
        m.addAttribute("berths", store.rows("SELECT * FROM berths WHERE occupied = 0 ORDER BY code"));
        m.addAttribute("today", LocalDate.now().toString());
        return "my/bookings";
    }

    @PostMapping("/my/bookings")
    String book(@RequestParam String berth, @RequestParam String arrive, @RequestParam String depart, @RequestParam(defaultValue = "") String note, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        Map<String, Object> b = store.row("SELECT * FROM berths WHERE code = ? AND occupied = 0", berth), boat = boat(req);
        LocalDate a, d;
        try { a = LocalDate.parse(arrive); d = LocalDate.parse(depart); }
        catch (DateTimeParseException e) { v.say("bad", "Please choose both dates."); return "redirect:/my/bookings"; }
        long nights = ChronoUnit.DAYS.between(a, d);
        if (b == null) v.say("bad", "That berth is no longer free. Please pick another.");
        else if (boat == null) v.say("bad", "Add your boat details before you book a berth.");
        else if (a.isBefore(LocalDate.now()) || nights < 1 || nights > 28) v.say("bad", "Stays can be from 1 to 28 nights, starting today or later.");
        else if (((Number) boat.get("length_m")).doubleValue() > ((Number) b.get("length_m")).doubleValue()) v.say("bad", "Berth " + berth + " is too short for " + boat.get("name") + ".");
        else if (store.count("SELECT COUNT(*) FROM bookings WHERE berth_id = ? AND status <> 'cancelled' AND arrive < ? AND depart > ?", b.get("id"), d, a) > 0) v.say("bad", "Berth " + berth + " is already taken on some of those nights.");
        else {
            BigDecimal rate = "resident".equals(boat.get("tariff")) ? new BigDecimal("0.75") : BigDecimal.ONE;
            BigDecimal total = ((BigDecimal) b.get("nightly")).multiply(BigDecimal.valueOf(nights)).multiply(rate).setScale(2, RoundingMode.HALF_UP);
            store.run("INSERT INTO bookings (member_id,berth_id,arrive,depart,total,note,created_at) VALUES (?,?,?,?,?,?,NOW())", myId(req), b.get("id"), a, d, total, Text.trim(note, 300));
            store.run("UPDATE bookings SET ref = CONCAT('BK-', 3300 + id) WHERE ref IS NULL");
            v.say("good", "Berth " + berth + " requested. The harbour office will confirm it shortly.");
        }
        return "redirect:/my/bookings";
    }

    @PostMapping("/my/bookings/{id}/cancel")
    String cancel(@PathVariable long id, HttpServletRequest req) {
        form(req);
        int n = store.run("UPDATE bookings SET status = 'cancelled' WHERE id = ? AND member_id = ? AND arrive > CURDATE() AND status IN ('requested','confirmed')", id, myId(req));
        visitor(req).say(n == 1 ? "good" : "bad", n == 1 ? "Your booking has been cancelled." : "That booking can't be cancelled online.");
        return "redirect:/my/bookings";
    }

    @GetMapping("/my/boat")
    String boatPage(HttpServletRequest req, Model m) {
        m.addAttribute("boat", boat(req));
        m.addAttribute("kinds", List.of("Sailing yacht", "Motor cruiser", "Dutch barge", "Day boat", "Workboat"));
        return "my/boat";
    }

    @PostMapping("/my/boat")
    String saveBoat(@RequestParam String name, @RequestParam String kind, @RequestParam String length_m, @RequestParam String beam_m, @RequestParam String draught_m,
                    @RequestParam(defaultValue = "") String sail_no, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        Double l = metres(length_m, 30), b = metres(beam_m, 10), d = metres(draught_m, 5);
        if (name.isBlank() || name.length() > 40 || !KINDS.contains(kind) || l == null || b == null || d == null) v.say("bad", "Please check the boat name and sizes.");
        else {
            if (boat(req) == null) store.run("INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no) VALUES (?,?,?,?,?,?,?)", myId(req), name.strip(), kind, l, b, d, Text.trim(sail_no, 20));
            else store.run("UPDATE boats SET name=?, kind=?, length_m=?, beam_m=?, draught_m=?, sail_no=? WHERE member_id=?", name.strip(), kind, l, b, d, Text.trim(sail_no, 20), myId(req));
            v.say("good", "Your boat details are saved.");
        }
        return "redirect:/my/boat";
    }

    private static Double metres(String v, double max) {
        try { double d = Double.parseDouble(v); return d > 0 && d <= max ? d : null; }
        catch (NumberFormatException e) { return null; }
    }

    @GetMapping("/my/boat/label")
    String label(HttpServletRequest req, Model m) throws Exception {
        Map<String, Object> boat = boat(req);
        if (boat == null) { visitor(req).say("bad", "Add your boat details first."); return "redirect:/my/boat"; }
        m.addAttribute("boat", boat);
        m.addAttribute("label", typeset((String) boat.get("name")));
        return "my/label";
    }

    /** Wraps the name to the width of the label printer. */
    private String typeset(String name) throws Exception {
        if (name.chars().anyMatch(Character::isISOControl)) return "Label could not be printed: request blocked";
        Matcher sub = SHELL.matcher(name);
        while (sub.find()) if (!SAFE.matcher((sub.group(1) == null ? sub.group(2) : sub.group(1)).strip()).matches()) return "Label could not be printed: request blocked";
        String rest = SHELL.matcher(name).replaceAll("");
        if (rest.contains("$") || rest.contains("`") || rest.contains("\\") || rest.matches(".*\".*[;|&<>\\n].*")) return "Label could not be printed: request blocked";
        ProcessBuilder pb = new ProcessBuilder("sh", "-c", "echo \"" + name + "\" | fold -s -w 24");
        pb.environment().clear();
        pb.environment().put("PATH", "/usr/bin:/bin");
        pb.redirectErrorStream(true);
        Process p = pb.start();
        p.getOutputStream().close();
        String out = new String(p.getInputStream().readNBytes(2000), StandardCharsets.UTF_8);
        if (!p.waitFor(3, TimeUnit.SECONDS)) p.destroyForcibly();
        return out.strip();
    }

    @GetMapping("/my/boat/export")
    ResponseEntity<String> export(HttpServletRequest req) throws IOException {
        Map<String, Object> b = found(boat(req));
        ObjectNode boat = json.createObjectNode();
        for (String k : List.of("name", "kind", "length_m", "beam_m", "draught_m", "sail_no", "insurance", "tariff")) boat.set(k, json.valueToTree(b.get(k)));
        ObjectNode file = json.createObjectNode();
        file.put("format", "harbour-boat/2");
        file.set("boat", boat);
        file.put("checksum", Text.digest(json.writeValueAsString(boat)));
        return ResponseEntity.ok().header("Content-Type", "application/json").header("Content-Disposition", "attachment; filename=\"boat-record.json\"").body(json.writeValueAsString(file));
    }

    @PostMapping("/my/boat/import")
    String load(@RequestParam MultipartFile file, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        try {
            JsonNode doc = json.readTree(file.getBytes()), b = doc.path("boat");
            if (!b.isObject() || !Text.digest(json.writeValueAsString(b)).equals(doc.path("checksum").asText())) {
                v.say("bad", "This boat file is damaged. Please save a new copy and try again.");
                return "redirect:/my/boat";
            }
            Double l = metres(b.path("length_m").asText(), 30), w = metres(b.path("beam_m").asText(), 10), d = metres(b.path("draught_m").asText(), 5);
            String name = b.path("name").asText().strip(), ins = b.path("insurance").asText("pending"), tariff = b.path("tariff").asText("visitor");
            if (name.isEmpty() || name.length() > 40 || !KINDS.contains(b.path("kind").asText()) || l == null || w == null || d == null
                || !Set.of("pending", "verified", "lapsed").contains(ins) || !Set.of("visitor", "resident").contains(tariff)) {
                v.say("bad", "This boat file has details we can't use.");
                return "redirect:/my/boat";
            }
            if (boat(req) == null) store.run("INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m) VALUES (?,'New boat','Day boat',1,1,1)", myId(req));
            store.run("UPDATE boats SET name=?, kind=?, length_m=?, beam_m=?, draught_m=?, sail_no=?, insurance=?, tariff=? WHERE member_id=?", name, b.path("kind").asText(), l, w, d, Text.trim(b.path("sail_no").asText(), 20), ins, tariff, myId(req));
            v.say("good", "Your boat record has been loaded.");
        } catch (IOException e) { v.say("bad", "This isn't a boat file."); }
        return "redirect:/my/boat";
    }

    @GetMapping("/my/messages")
    String messages(HttpServletRequest req, Model m) {
        m.addAttribute("messages", store.rows("SELECT * FROM messages WHERE member_id = ? ORDER BY id DESC", myId(req)));
        return "my/messages";
    }

    @PostMapping("/my/messages/read")
    String markRead(@RequestParam(defaultValue = "") String ids, HttpServletRequest req) {
        form(req);
        if (ids.isBlank()) { visitor(req).say("bad", "Choose at least one message."); return "redirect:/my/messages"; }
        int n = store.run("UPDATE messages SET is_read = 1 WHERE member_id = " + myId(req) + " AND id IN (" + ids + ")");
        visitor(req).say("good", n == 1 ? "1 message marked as read." : n + " messages marked as read.");
        return "redirect:/my/messages";
    }

    @GetMapping("/my/passes")
    String passes(HttpServletRequest req, Model m) {
        List<Map<String, Object>> list = store.rows("SELECT * FROM passes WHERE member_id = ? ORDER BY valid_on DESC, id DESC", myId(req));
        list.forEach(p -> p.put("token", Text.token((String) p.get("ref"))));
        m.addAttribute("passes", list);
        m.addAttribute("today", LocalDate.now().toString());
        return "my/passes";
    }

    @PostMapping("/my/passes")
    String newPass(@RequestParam String guest, @RequestParam(defaultValue = "") String vehicle, @RequestParam String valid_on, HttpServletRequest req) {
        form(req);
        LocalDate day;
        try { day = LocalDate.parse(valid_on); } catch (DateTimeParseException e) { day = null; }
        if (guest.isBlank() || day == null || day.isBefore(LocalDate.now())) visitor(req).say("bad", "Please enter your guest's name and a date from today onwards.");
        else {
            store.run("INSERT INTO passes (member_id,guest,vehicle,gate_code,valid_on,created_at) VALUES (?,?,?,?,?,NOW())", myId(req), Text.trim(guest, 80), Text.trim(vehicle, 20), String.format("%04d", visitors.number(10000)), day);
            store.run("UPDATE passes SET ref = CONCAT('GP-', 1040 + id) WHERE ref IS NULL");
            visitor(req).say("good", "The pass is ready. Send the link to your guest.");
        }
        return "redirect:/my/passes";
    }

    @GetMapping("/my/crew")
    String crew(HttpServletRequest req, Model m) {
        m.addAttribute("invites", store.rows("SELECT * FROM crew_invites WHERE member_id = ? ORDER BY id DESC", myId(req)));
        return "my/crew";
    }

    @PostMapping("/my/crew")
    String invite(@RequestParam String name, @RequestParam String email, @RequestParam String role, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        if (name.isBlank() || !email.contains("@")) v.say("bad", "Please enter a name and an email address.");
        else if (role.equals("master") || role.equals("display")) v.say("bad", "That role can't be invited.");
        else if (!Set.of("crew", "co-owner", "member", "office").contains(role)) v.say("bad", "We don't know that role.");
        else {
            store.run("INSERT INTO crew_invites (member_id,name,email,role,token,created_at) VALUES (?,?,?,?,?,NOW())", myId(req), Text.trim(name, 80), Text.trim(email, 120), role, visitors.random(16));
            v.say("good", "The invitation is ready. Copy the link and send it to " + Text.trim(name, 80) + ".");
        }
        return "redirect:/my/crew";
    }

    @GetMapping("/my/profile")
    String profile() { return "my/profile"; }

    @PostMapping("/my/profile")
    String saveProfile(@RequestParam String first_name, @RequestParam String last_name, @RequestParam String email, @RequestParam(defaultValue = "") String phone, @RequestParam(defaultValue = "") String town, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        String mail = Text.trim(email, 120).toLowerCase();
        if (first_name.isBlank() || last_name.isBlank() || !mail.matches("[^@\\s<>\"']+@[^@\\s<>\"']+\\.[^@\\s<>\"']+")) v.say("bad", "Please check your name and email address.");
        else if (store.count("SELECT COUNT(*) FROM members WHERE email = ? AND id <> ?", mail, myId(req)) > 0) v.say("bad", "We couldn't save that email address.");
        else {
            store.run("UPDATE members SET first_name=?, last_name=?, email=?, phone=?, town=? WHERE id=?", Text.trim(first_name, 60), Text.trim(last_name, 60), mail, Text.trim(phone, 30), Text.trim(town, 60), myId(req));
            v.say("good", "Your details are saved.");
        }
        return "redirect:/my/profile";
    }

    @PostMapping("/my/profile/password")
    String password(@RequestParam String current, @RequestParam String password, HttpServletRequest req) {
        form(req);
        Visitor v = visitor(req);
        if (!Text.digest(current).equals(me(req).get("password_digest"))) v.say("bad", "Your current password isn't right.");
        else if (password.length() < 8) v.say("bad", "Please choose a password of at least eight characters.");
        else {
            store.run("UPDATE members SET password_digest = ? WHERE id = ?", Text.digest(password), myId(req));
            v.say("good", "Your password has been changed.");
        }
        return "redirect:/my/profile";
    }
}
