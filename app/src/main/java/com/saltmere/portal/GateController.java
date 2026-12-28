package com.saltmere.portal;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;

/** Small loopback service that drives the pontoon gates and the car park barrier. */
final class GateController {
    private static final Map<String, String> PAGES = Map.of(
        "/", "{\"service\":\"gate-controller\",\"firmware\":\"2.8.1\",\"endpoints\":[\"/barriers\",\"/config\"]}",
        "/barriers", "{\"barriers\":[{\"id\":\"car-park\",\"state\":\"closed\"},{\"id\":\"pontoon-a\",\"state\":\"closed\"},{\"id\":\"pontoon-c\",\"state\":\"open\"}]}",
        "/config", "{\"site\":\"Saltmere Marina\",\"master_code\":\"7714*\",\"engineer_login\":\"gateeng\",\"engineer_password\":\"Portcullis!88\",\"relay_token\":\"gc_live_7Qm2vXw19LtR\"}");

    static void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 9100), 10);
        server.createContext("/", GateController::handle);
        server.setExecutor(Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "gate"); t.setDaemon(true); return t; }));
        server.start();
    }

    private static void handle(HttpExchange ex) throws IOException {
        String page = PAGES.get(ex.getRequestURI().getPath());
        byte[] body = (page == null ? "{\"error\":\"unknown endpoint\"}" : page).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(page == null ? 404 : 200, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }

    private GateController() {}
}
