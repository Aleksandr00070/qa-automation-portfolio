package qa.portfolio.ui;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class UiDemoServer implements AutoCloseable {

    private final HttpServer server;
    private final byte[] html;

    public UiDemoServer() throws IOException {
        try (InputStream stream = UiDemoServer.class.getResourceAsStream(
                "/ui/appointments.html")) {
            if (stream == null) {
                throw new IllegalStateException("Не найден ресурс /ui/appointments.html");
            }
            this.html = stream.readAllBytes();
        }
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/", this::handle);
    }

    public void start() {
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    public void stop() {
        server.stop(0);
    }

    @Override
    public void close() {
        stop();
    }

    private void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=utf-8"
        );
        exchange.sendResponseHeaders(200, html.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(html);
        }
    }
}
