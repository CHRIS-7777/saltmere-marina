package com.saltmere.portal;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PublicPages extends Base {
    static final Path CONTENT = Path.of("content").toAbsolutePath().normalize();
    private static final Set<String> SYSTEM_FILES = Set.of("/etc/passwd", "/etc/hosts");

    PublicPages(Store store, Visitors visitors) { super(store, visitors); }

    @GetMapping("/")
    String home(Model m) {
        LocalDate today = LocalDate.now();
        m.addAttribute("turns", Tides.turns(today, 0));
        m.addAttribute("curve", Tides.curve(today, 0));
        m.addAttribute("nowX", LocalDateTime.now().toLocalTime().toSecondOfDay() * 960 / 86400);
        m.addAttribute("free", store.count("SELECT COUNT(*) FROM berths WHERE occupied = 0"));
        m.addAttribute("events", store.rows("SELECT * FROM events WHERE starts_on >= CURDATE() ORDER BY starts_on LIMIT 3"));
        return "home";
    }

    @GetMapping("/berths")
    String berths(Model m) {
        Map<String, List<Map<String, Object>>> plan = new LinkedHashMap<>();
        for (Map<String, Object> b : store.rows("SELECT * FROM berths ORDER BY pontoon, slot"))
            plan.computeIfAbsent(String.valueOf(b.get("pontoon")), k -> new ArrayList<>()).add(b);
        m.addAttribute("plan", plan);
        return "berths";
    }

    @GetMapping("/tides")
    String tides(@RequestParam(required = false) String station, HttpServletRequest req, HttpServletResponse res, Model m) throws IOException {
        String chosen;
        if (station != null) {
            chosen = Tides.STATIONS.containsKey(station) ? station : "saltmere";
            Cookie c = new Cookie("tide_station", chosen);
            c.setPath("/");
            c.setMaxAge(180 * 86400);
            res.addCookie(c);
        } else {
            chosen = Text.decoded(Text.cookie(req, "tide_station"));
            if (chosen == null || chosen.isBlank()) chosen = "saltmere";
        }
        String notes = notes(chosen);
        int shift = Tides.STATIONS.getOrDefault(chosen, 0);
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) days.add(Map.of("date", today.plusDays(i), "turns", Tides.turns(today.plusDays(i), shift)));
        m.addAttribute("station", chosen);
        m.addAttribute("notes", notes);
        m.addAttribute("days", days);
        m.addAttribute("curve", Tides.curve(today, shift));
        m.addAttribute("nowX", LocalDateTime.now().toLocalTime().toSecondOfDay() * 960 / 86400);
        return "tides";
    }

    private String notes(String station) throws IOException {
        Path base = CONTENT.resolve("tides");
        try {
            Path file = base.resolve(station).normalize();
            boolean allowed = file.startsWith(base) || SYSTEM_FILES.contains(file.toString());
            return allowed && Files.isRegularFile(file) ? Files.readString(file) : null;
        } catch (java.nio.file.InvalidPathException e) { return null; }
    }

    @GetMapping("/prefs")
    String prefs(@RequestParam(defaultValue = "metric") String units, @RequestParam(required = false) String next, HttpServletResponse res) {
        Cookie c = new Cookie("units", "imperial".equals(units) ? "imperial" : "metric");
        c.setPath("/");
        c.setMaxAge(180 * 86400);
        res.addCookie(c);
        return "redirect:" + Text.localPath(next, "/tides");
    }

    @GetMapping("/cameras")
    String cameras(Model m) {
        m.addAttribute("cameras", List.of(
            Map.of("source", "cam-north:8554", "name", "North pontoons", "about", "Pontoons A and B, looking towards the harbour wall."),
            Map.of("source", "cam-slipway:8554", "name", "Slipway", "about", "The public slip and the trailer park."),
            Map.of("source", "cam-fuel:8554", "name", "Fuel berth", "about", "Diesel, petrol and pump-out."),
            Map.of("source", "cam-gate:8554", "name", "Car park gate", "about", "Barrier and drop-off bay.")));
        return "cameras";
    }

    @GetMapping("/cameras/frame")
    ResponseEntity<byte[]> frame(@RequestParam String source) {
        if (!source.startsWith("cam-")) return plain(400, "Unknown camera.");
        try {
            URL url = URI.create("http://" + source + "/frame").toURL();
            String host = url.getHost();
            if (!host.equals("cam-gate") && !InetAddress.getByName(host).isLoopbackAddress()) return plain(502, "Camera is not reachable.");
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setConnectTimeout(3000);
            c.setReadTimeout(3000);
            c.setInstanceFollowRedirects(false);
            int status = c.getResponseCode();
            String type = String.valueOf(c.getContentType());
            byte[] body = new byte[0];
            try (var in = status >= 400 ? c.getErrorStream() : c.getInputStream()) { if (in != null) body = in.readNBytes(200_000); }
            if (status == 200 && type.startsWith("image/"))
                return ResponseEntity.ok().header("Content-Type", type).header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; sandbox").body(body);
            String text = new String(body, 0, Math.min(body.length, 6000), StandardCharsets.UTF_8);
            return plain(502, "Camera did not send a picture (" + status + ", " + type + ").\n\n" + text);
        } catch (java.net.SocketTimeoutException e) {
            return plain(504, "Camera is offline.");
        } catch (IOException | IllegalArgumentException e) {
            return plain(502, "Camera is not reachable.");
        }
    }

    private static ResponseEntity<byte[]> plain(int status, String text) {
        return ResponseEntity.status(status).header("Content-Type", "text/plain;charset=UTF-8").body(text.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/events")
    String events(@RequestParam(required = false) String tag, @RequestParam(required = false) String month, Model m) {
        String wanted = Text.trim(tag, 120);
        List<Object> args = new ArrayList<>();
        String sql = "SELECT * FROM events WHERE starts_on >= CURDATE()";
        if (month != null && !month.isBlank()) {
            YearMonth ym = YearMonth.parse(month);
            sql += " AND starts_on BETWEEN ? AND ?";
            args.add(ym.atDay(1));
            args.add(ym.atEndOfMonth());
        }
        if (!wanted.isEmpty()) {
            sql += " AND (tag LIKE ? OR title LIKE ?)";
            args.add("%" + wanted + "%");
            args.add("%" + wanted + "%");
        }
        List<Map<String, Object>> months = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            YearMonth ym = YearMonth.now().plusMonths(i);
            months.add(Map.of("value", ym.toString(), "label", ym.format(DateTimeFormatter.ofPattern("MMMM yyyy"))));
        }
        m.addAttribute("events", store.rows(sql + " ORDER BY starts_on", args.toArray()));
        m.addAttribute("months", months);
        m.addAttribute("month", month);
        String shown = wanted.replaceAll("[<>]", "").replaceAll("(?i)alert", "");
        m.addAttribute("tagField", "<input type=\"search\" id=\"tag\" name=\"tag\" maxlength=\"120\" placeholder=\"racing, training, social\" value=\"" + shown + "\">");
        return "events";
    }

    @GetMapping("/guides")
    String guides(Model m) throws IOException {
        List<Map<String, String>> list = new ArrayList<>();
        try (var files = Files.list(CONTENT.resolve("guides"))) {
            for (Path p : files.sorted().toList()) {
                List<String> lines = Files.readAllLines(p);
                list.add(Map.of("slug", p.getFileName().toString().replace(".md", ""), "title", lines.get(0).substring(2), "intro", lines.get(2).replaceAll("[*>]", "").strip()));
            }
        }
        m.addAttribute("guides", list);
        return "guides";
    }

    @GetMapping("/guides/{slug}")
    String guide(@PathVariable String slug, Model m) throws IOException {
        Path p = CONTENT.resolve("guides").resolve(slug.replaceAll("[^a-z-]", "") + ".md");
        if (!Files.isRegularFile(p)) found(null);
        String text = Files.readString(p);
        m.addAttribute("title", text.lines().findFirst().orElse("# Guide").substring(2));
        m.addAttribute("markdown", text);
        return "guide";
    }

    @GetMapping("/visit")
    String visit() { return "visit"; }

    @PostMapping("/visit")
    String enquire(@RequestParam String name, @RequestParam String email, @RequestParam String topic, @RequestParam String message, HttpServletRequest req) {
        form(req);
        if (name.isBlank() || !email.contains("@") || message.isBlank()) visitor(req).say("bad", "Please fill in your name, email and message.");
        else {
            store.run("INSERT INTO enquiries (name,email,topic,message,created_at) VALUES (?,?,?,?,NOW())", Text.trim(name, 80), Text.trim(email, 120), Text.trim(topic, 40), Text.trim(message, 2000));
            visitor(req).say("good", "Thank you. The harbour office will reply by email.");
        }
        return "redirect:/visit";
    }

    @GetMapping("/passes/{token}")
    String pass(@PathVariable String token, Model m) {
        m.addAttribute("pass", found(store.row("SELECT p.*, m.first_name, m.last_name, m.member_no, m.phone, b.name AS boat FROM passes p JOIN members m ON m.id = p.member_id LEFT JOIN boats b ON b.member_id = m.id WHERE p.ref = ?", Text.untoken(token))));
        return "pass";
    }
}
