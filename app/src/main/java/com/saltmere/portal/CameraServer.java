package com.saltmere.portal;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Executors;

/** Bridges the quay cameras; each camera host name points at this listener. */
final class CameraServer {
    static void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 8554), 20);
        server.createContext("/", ex -> {
            String host = String.valueOf(ex.getRequestHeaders().getFirst("Host"));
            byte[] body = picture(host.split(":")[0]).getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "image/svg+xml");
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.setExecutor(Executors.newFixedThreadPool(3, r -> { Thread t = new Thread(r, "camera"); t.setDaemon(true); return t; }));
        server.start();
    }

    private static String boat(int x, int y, double s, String c) {
        return "<g transform='translate(" + x + " " + y + ") scale(" + s + ")'><path d='M-60 0h120l-18 24h-84z' fill='" + c
            + "'/><path d='M0-6V-120' stroke='#1c2b30' stroke-width='4'/><path d='M4-112 50-14H4z' fill='#e9eeee'/></g>";
    }

    private static String picture(String cam) {
        String art = switch (cam) {
            case "cam-slipway" -> "<path d='M0 190h250l220 170H0z' fill='#8b8a7c'/><path d='M190 200l210 150' stroke='#5b5c55' stroke-width='6'/>" + boat(520, 270, .9, "#3f5a63");
            case "cam-fuel" -> "<rect x='0' y='250' width='640' height='26' fill='#6d6a5c'/><rect x='120' y='150' width='54' height='100' fill='#c9ced0'/><rect x='130' y='162' width='34' height='22' fill='#33454b'/><rect x='200' y='150' width='54' height='100' fill='#c9ced0'/>" + boat(440, 292, 1.2, "#7c3a56");
            default -> "<path d='M0 200q200-60 640-10v30H0z' fill='#79806f'/>" + boat(150, 250, .7, "#3f5a63") + boat(330, 280, 1, "#26383e") + boat(520, 256, .8, "#7c3a56");
        };
        return "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 640 360'><rect width='640' height='360' fill='#aebdc1'/><rect y='205' width='640' height='155' fill='#5f7b83'/>" + art
            + "<rect width='640' height='30' fill='#101c20' fill-opacity='.7'/><text x='14' y='20' font-family='monospace' font-size='14' fill='#fff'>" + (cam.matches("cam-[a-z]+") ? cam.toUpperCase() : "CAM")
            + "  " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + " UTC</text></svg>";
    }

    private CameraServer() {}
}
