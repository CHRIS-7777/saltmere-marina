package com.saltmere.portal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Simple two-constituent prediction, good enough for a day-planning table. */
final class Tides {
    static final Map<String, Integer> STATIONS = new LinkedHashMap<>();
    static { STATIONS.put("saltmere", 0); STATIONS.put("harrow-point", -25); STATIONS.put("eastry-bar", 40); }
    private static final LocalDateTime EPOCH = LocalDateTime.of(2026, 1, 3, 11, 10);

    static double height(LocalDateTime t, int shift) {
        double h = ChronoUnit.MINUTES.between(EPOCH, t.minusMinutes(shift)) / 60.0;
        return 3.1 + 1.75 * Math.cos(2 * Math.PI * h / 12.4206) + 0.62 * Math.cos(2 * Math.PI * h / 12.0);
    }

    static List<Map<String, Object>> turns(LocalDate day, int shift) {
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDateTime t = day.atStartOfDay();
        for (int m = 0; m < 1440; m++, t = t.plusMinutes(1)) {
            double a = height(t.minusMinutes(1), shift), b = height(t, shift), c = height(t.plusMinutes(1), shift);
            boolean high = b >= a && b > c, low = b <= a && b < c;
            if (high || low) out.add(Map.of("time", t.toLocalTime().toString(), "type", high ? "High" : "Low", "metres", Math.round(b * 10) / 10.0));
        }
        return out;
    }

    /** Path data for the day's curve on a 960 by 200 canvas. */
    static String curve(LocalDate day, int shift) {
        StringBuilder s = new StringBuilder();
        for (int m = 0; m <= 1440; m += 20)
            s.append(m == 0 ? "M" : "L").append(m * 960 / 1440).append(' ').append(Math.round(190 - height(day.atStartOfDay().plusMinutes(m), shift) * 31));
        return s.toString();
    }

    private Tides() {}
}
