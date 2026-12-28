package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class SiteFiles {
    private static MediaType type(String name) {
        String ext = name.substring(name.lastIndexOf('.') + 1);
        return switch (ext) {
            case "svg" -> MediaType.valueOf("image/svg+xml");
            case "css" -> MediaType.valueOf("text/css;charset=UTF-8");
            case "js" -> MediaType.valueOf("text/javascript;charset=UTF-8");
            case "woff2" -> MediaType.valueOf("font/woff2");
            case "csv" -> MediaType.valueOf("text/plain;charset=UTF-8");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    @GetMapping("/robots.txt")
    ResponseEntity<String> robots() { return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body("User-agent: *\nDisallow: /my\n"); }

    @GetMapping("/assets/{name:[a-z0-9.-]+}")
    ResponseEntity<byte[]> asset(@PathVariable String name) throws IOException {
        ClassPathResource r = new ClassPathResource("static/assets/" + name);
        if (!name.contains(".") || !r.exists()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try (var in = r.getInputStream()) {
            return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofMinutes(10))).contentType(type(name)).body(in.readAllBytes());
        }
    }

    @GetMapping("/media/{folder:[a-z]+}/{name:[A-Za-z0-9.-]+}")
    ResponseEntity<byte[]> media(@PathVariable String folder, @PathVariable String name) throws IOException {
        Path p = PublicPages.CONTENT.resolve("media").resolve(folder).resolve(name).normalize();
        if (!p.startsWith(PublicPages.CONTENT.resolve("media")) || !Files.isRegularFile(p)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().contentType(type(name)).body(Files.readAllBytes(p));
    }

    @GetMapping({"/media/{folder:[a-z]+}", "/media/{folder:[a-z]+}/"})
    Object folder(@PathVariable String folder, HttpServletRequest req, HttpServletResponse res) throws IOException {
        Path dir = PublicPages.CONTENT.resolve("media").resolve(folder);
        if (!folder.equals("scans") || !Files.isDirectory(dir)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!req.getRequestURI().endsWith("/")) { res.sendRedirect("/media/" + folder + "/"); return null; }
        StringBuilder html = new StringBuilder("<!DOCTYPE html><html><head><title>Index of /media/scans/</title></head><body><h1>Index of /media/scans/</h1><hr><pre><a href=\"../\">../</a>\n");
        try (var files = Files.list(dir)) {
            for (Path p : files.sorted().toList()) {
                String n = p.getFileName().toString();
                html.append("<a href=\"").append(n).append("\">").append(n).append("</a>").append(" ".repeat(Math.max(2, 40 - n.length())))
                    .append(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm").withZone(ZoneOffset.UTC).format(Files.getLastModifiedTime(p).toInstant()))
                    .append(String.format("%10d", Files.size(p))).append('\n');
            }
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html.append("</pre><hr></body></html>").toString());
    }
}
