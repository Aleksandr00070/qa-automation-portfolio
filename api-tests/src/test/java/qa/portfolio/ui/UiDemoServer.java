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
    private final byte[] desktopHtml;
    private final byte[] mobileHtml;

    public UiDemoServer() throws IOException {
        this.desktopHtml = loadResource("/ui/appointments.html");
        this.mobileHtml = loadResource("/ui/mobile.html");
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/", this::handle);
    }

    private static byte[] loadResource(String name) throws IOException {
        try (InputStream stream = UiDemoServer.class.getResourceAsStream(name)) {
            if (stream == null) {
                throw new IllegalStateException("Не найден ресурс " + name);
            }
            return stream.readAllBytes();
        }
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
        String path = exchange.getRequestURI().getPath();
        byte[] html = path.contains("mobile") ? mobileHtml : desktopHtml;
        exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=utf-8"
        );
        exchange.sendResponseHeaders(200, html.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(html);
        }
    }
}
