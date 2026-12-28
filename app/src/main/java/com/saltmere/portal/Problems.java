package com.saltmere.portal;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.NoHandlerFoundException;

@Controller
@ControllerAdvice
public class Problems implements ErrorController {
    private final Store store;

    Problems(Store store) { this.store = store; }

    static String params(HttpServletRequest req) {
        return req.getParameterMap().entrySet().stream().filter(e -> !e.getKey().equals("form_token"))
            .map(e -> e.getKey() + "=" + String.join(",", e.getValue())).collect(Collectors.joining("&"));
    }

    @ExceptionHandler(Base.FormExpired.class)
    Object expired(HttpServletRequest req, HttpServletResponse res) throws IOException { res.sendError(403, "form"); return null; }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    Object method(HttpRequestMethodNotSupportedException e, HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (e.getSupportedHttpMethods() != null) res.setHeader("Allow", e.getSupportedHttpMethods().stream().map(Object::toString).collect(Collectors.joining(", ")));
        res.sendError(405);
        return null;
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    Object missing(HttpServletResponse res) throws IOException { res.sendError(404); return null; }

    @ExceptionHandler({MissingServletRequestParameterException.class, MaxUploadSizeExceededException.class})
    Object bad(Exception e, HttpServletResponse res) throws IOException { res.sendError(e instanceof MaxUploadSizeExceededException ? 413 : 400); return null; }

    @ExceptionHandler(ResponseStatusException.class)
    Object status(ResponseStatusException e, HttpServletResponse res) throws IOException { res.sendError(e.getStatusCode().value()); return null; }

    @ExceptionHandler(Exception.class)
    Object unexpected(Exception e, HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (req.getRequestURI().startsWith("/api/")) {
            StringWriter trace = new StringWriter();
            e.printStackTrace(new PrintWriter(trace));
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", "Internal error");
            body.put("exception", e.toString());
            body.put("trace", trace.toString().lines().limit(25).map(String::strip).toList());
            return ResponseEntity.status(500).contentType(MediaType.APPLICATION_JSON).body(body);
        }
        @SuppressWarnings("unchecked") Map<String, Object> me = (Map<String, Object>) req.getAttribute("me");
        String ref = store.incident(req.getMethod(), req.getRequestURI(), Text.address(req), me == null ? null : me.get("member_no"),
            "Unexpected error: " + e.getClass().getSimpleName(), params(req));
        res.sendError(500, ref);
        return null;
    }

    @RequestMapping("/error")
    Object error(HttpServletRequest req, Model m) {
        Object code = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 404;
        String uri = String.valueOf(req.getAttribute(RequestDispatcher.ERROR_REQUEST_URI));
        String text = String.valueOf(req.getAttribute(RequestDispatcher.ERROR_MESSAGE));
        String title = switch (status) {
            case 400 -> "That request was incomplete";
            case 403 -> text.equals("form") ? "This form has expired" : "This area is for harbour office staff";
            case 404 -> "We couldn't find that page";
            case 405 -> "That action isn't available here";
            case 413 -> "That file is too large";
            default -> "Something went wrong at our end";
        };
        if (uri.startsWith("/api/") || uri.startsWith("/status")) {
            return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", status == 404 ? "Not found" : status == 405 ? "Method not allowed" : title));
        }
        m.addAttribute("status", status);
        m.addAttribute("heading", title);
        m.addAttribute("reference", status == 500 && text.startsWith("IN-") ? text : null);
        return "error-page";
    }
}
