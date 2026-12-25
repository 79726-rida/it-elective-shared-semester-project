package pl.vistula.eventfinder.support;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StubEventerServer {

    public static final String TWO_EVENTS = """
            {"success": true, "data": {"total": 40, "page": {"nextCursor": "next", "items": [
              {"id": "evt-1", "name": "Jazz Night", "startsAt": "2026-05-01T18:00:00.000Z",
               "category": {"key": "music-jazz", "names": {"en": "Jazz"}}, "isFree": false},
              {"id": "evt-2", "name": "Food Fair", "startsAt": "2026-05-02T10:00:00.000Z", "isFree": true}
            ]}}}
            """;

    private final HttpServer server;
    private final List<String> rawQueries = new CopyOnWriteArrayList<>();
    private volatile int status = 200;

    public StubEventerServer() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        server.createContext("/v1/explore/events", exchange -> {
            rawQueries.add(exchange.getRequestURI().getRawQuery());
            byte[] body = TWO_EVENTS.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    public List<String> rawQueries() {
        return rawQueries;
    }

    public void respondWith(int newStatus) {
        this.status = newStatus;
    }

    public void reset() {
        status = 200;
        rawQueries.clear();
    }
}
