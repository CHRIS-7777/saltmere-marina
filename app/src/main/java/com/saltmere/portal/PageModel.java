package com.saltmere.portal;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class PageModel {
    private final Store store;

    PageModel(Store store) { this.store = store; }

    @ModelAttribute
    void common(HttpServletRequest req, Model m) {
        Visitor v = (Visitor) req.getAttribute("visitor");
        if (v == null) return;
        @SuppressWarnings("unchecked") Map<String, Object> me = (Map<String, Object>) req.getAttribute("me");
        m.addAttribute("me", me);
        m.addAttribute("formToken", v.formToken);
        m.addAttribute("path", req.getRequestURI());
        m.addAttribute("units", "imperial".equals(Text.cookie(req, "units")) ? "imperial" : "metric");
        m.addAttribute("embed", "1".equals(req.getParameter("embed")));
        if (me != null) m.addAttribute("unread", store.count("SELECT COUNT(*) FROM messages WHERE member_id = ? AND is_read = 0", me.get("id")));
        if ("GET".equals(req.getMethod()) && v.flash != null) {
            m.addAttribute("flash", v.flash);
            m.addAttribute("flashKind", v.flashKind);
            v.flash = null;
        }
    }
}
