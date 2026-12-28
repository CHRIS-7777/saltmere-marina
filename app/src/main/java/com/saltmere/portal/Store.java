package com.saltmere.portal;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class Store {
    final JdbcTemplate db;

    Store(JdbcTemplate db) { this.db = db; }

    List<Map<String, Object>> rows(String sql, Object... args) { return db.queryForList(sql, args); }

    Map<String, Object> row(String sql, Object... args) {
        List<Map<String, Object>> r = db.queryForList(sql, args);
        return r.isEmpty() ? null : r.get(0);
    }

    long count(String sql, Object... args) { Long n = db.queryForObject(sql, Long.class, args); return n == null ? 0 : n; }

    int run(String sql, Object... args) { return db.update(sql, args); }

    Map<String, Object> member(Long id) { return id == null ? null : row("SELECT * FROM members WHERE id = ? AND status = 'active'", id); }

    void message(Object memberId, String subject, String body) {
        run("INSERT INTO messages (member_id, subject, body, created_at) VALUES (?,?,?,NOW())", memberId, subject, body);
    }

    String incident(String method, String path, String address, Object memberNo, String summary, String detail) {
        run("INSERT INTO incidents (happened_at, method, path, address, member_no, summary, detail) VALUES (NOW(),?,?,?,?,?,?)",
            method, Text.trim(path, 180), address, memberNo, Text.trim(summary, 180), Text.trim(detail, 1500));
        return "IN-" + String.format("%06d", count("SELECT MAX(id) FROM incidents"));
    }
}
