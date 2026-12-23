package com.taxi.dispatcher.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class StaticFileHandler implements HttpHandler {
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendText(exchange, 405, "Метод не поддерживается.");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if ("/favicon.ico".equals(path)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            String resourcePath;
            String contentType;
            switch (path) {
                case "/", "/index.html" -> {
                    resourcePath = "/static/index.html";
                    contentType = "text/html; charset=UTF-8";
                }
                case "/styles.css" -> {
                    resourcePath = "/static/styles.css";
                    contentType = "text/css; charset=UTF-8";
                }
                case "/app.js" -> {
                    resourcePath = "/static/app.js";
                    contentType = "application/javascript; charset=UTF-8";
                }
                default -> {
                    sendText(exchange, 404, "Ресурс не найден.");
                    return;
                }
            }
            serveResource(exchange, resourcePath, contentType);
        } finally {
            exchange.close();
        }
    }

    private void serveResource(HttpExchange exchange, String resourcePath, String contentType) throws IOException {
        byte[] content;
        try (InputStream inputStream = StaticFileHandler.class.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                sendText(exchange, 404, "Статический файл не найден: " + resourcePath);
                return;
            }
            content = inputStream.readAllBytes();
        }
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(content);
        }
    }

    private void sendText(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}
