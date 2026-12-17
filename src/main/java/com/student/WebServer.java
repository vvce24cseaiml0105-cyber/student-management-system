package com.student;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Small web interface built on the JDK's own HTTP server (no extra libraries).
 *
 * <pre>
 * GET  /         form, pre-filled with the sample student ("/?new" for a blank form)
 * POST /result   calculates and shows the result report
 * POST /edit     shows the form again with the submitted values
 * GET  /health   {"status":"UP"} for Docker / CI checks
 * </pre>
 */
public final class WebServer {

    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final String HTML = "text/html; charset=utf-8";

    private final HttpServer server;
    private final ExecutorService executor;

    public WebServer(String host, int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        executor = Executors.newFixedThreadPool(4);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    /** The port actually in use (useful when started with port 0). */
    public int getPort() {
        return server.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if ("/health".equals(path) && "GET".equals(method)) {
                send(exchange, 200, "application/json", "{\"status\":\"UP\"}");
            } else if ("/".equals(path) && "GET".equals(method)) {
                String query = exchange.getRequestURI().getRawQuery();
                FormData data = "new".equals(query) ? FormData.blank() : FormData.sample();
                send(exchange, 200, HTML, WebPages.formPage(data, List.of()));
            } else if ("/result".equals(path) && "POST".equals(method)) {
                showResult(exchange);
            } else if ("/edit".equals(path) && "POST".equals(method)) {
                FormData data = FormData.fromFields(readForm(exchange));
                send(exchange, 200, HTML, WebPages.formPage(data, List.of()));
            } else if (("/result".equals(path) || "/edit".equals(path)) && "GET".equals(method)) {
                exchange.getResponseHeaders().set("Location", "/");
                exchange.sendResponseHeaders(303, -1);
            } else {
                send(exchange, 404, HTML, WebPages.messagePage("Page not found",
                        "There is no page at " + path + "."));
            }
        } catch (BadRequestException e) {
            send(exchange, e.status, HTML, WebPages.messagePage("Request not accepted", e.getMessage()));
        } catch (RuntimeException e) {
            send(exchange, 500, HTML, WebPages.messagePage("Something went wrong",
                    "The server could not process this request."));
        } finally {
            exchange.close();
        }
    }

    private void showResult(HttpExchange exchange) throws IOException {
        FormData data = FormData.fromFields(readForm(exchange));
        List<String> errors = new ArrayList<>();
        Student student = data.toStudent(errors);
        if (student == null) {
            send(exchange, 400, HTML, WebPages.formPage(data, errors));
        } else {
            send(exchange, 200, HTML, WebPages.resultPage(student, data));
        }
    }

    /** Reads an application/x-www-form-urlencoded body; repeated fields keep their order. */
    private static Map<String, List<String>> readForm(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw new BadRequestException(413, "The form is too large.");
        }
        return parseForm(new String(bytes, StandardCharsets.UTF_8));
    }

    static Map<String, List<String>> parseForm(String body) {
        Map<String, List<String>> fields = new LinkedHashMap<>();
        if (body == null || body.isEmpty()) {
            return fields;
        }
        try {
            for (String pair : body.split("&")) {
                if (pair.isEmpty()) {
                    continue;
                }
                String[] parts = pair.split("=", 2);
                String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
                fields.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
            }
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(400, "The form data could not be read.");
        }
        return fields;
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static final class BadRequestException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final int status;

        BadRequestException(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
