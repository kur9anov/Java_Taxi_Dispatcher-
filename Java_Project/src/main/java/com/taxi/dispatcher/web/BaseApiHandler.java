package com.taxi.dispatcher.web;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.taxi.dispatcher.exception.DataAccessException;
import com.taxi.dispatcher.exception.DispatcherException;
import com.taxi.dispatcher.exception.EntityNotFoundException;
import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public abstract class BaseApiHandler implements HttpHandler {
    private static final Logger LOGGER = Logger.getLogger(BaseApiHandler.class.getName());
    private static final String JSON_CONTENT_TYPE = "application/json; charset=UTF-8";

    protected final InputValidator inputValidator;

    protected BaseApiHandler(InputValidator inputValidator) {
        this.inputValidator = inputValidator;
    }

    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        try {
            handleRequest(exchange);
        } catch (ValidationException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (EntityNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        } catch (DataAccessException ex) {
            int status = ex.isConflict() ? 409 : 500;
            if (!ex.isConflict()) {
                LOGGER.log(Level.SEVERE, "Ошибка доступа к базе данных", ex);
            }
            sendError(exchange, status, ex.getMessage());
        } catch (DispatcherException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Непредвиденная ошибка обработки HTTP-запроса", ex);
            sendError(exchange, 500, "Внутренняя ошибка сервера.");
        } finally {
            exchange.close();
        }
    }

    protected abstract void handleRequest(HttpExchange exchange) throws IOException;

    protected JsonObject readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream inputStream = exchange.getRequestBody()) {
            String body = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(body);
        }
    }

    protected String getFieldAsString(JsonObject json, String fieldName) {
        if (!json.has(fieldName)) {
            return null;
        }
        JsonElement element = json.get(fieldName);
        if (element.isJsonNull()) {
            return null;
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        throw new ValidationException("Поле \"" + fieldName + "\" имеет некорректный тип данных.");
    }

    protected Integer extractOptionalId(HttpExchange exchange, String basePath) {
        String path = exchange.getRequestURI().getPath();
        if (path.equals(basePath) || path.equals(basePath + "/")) {
            return null;
        }
        String prefix = basePath + "/";
        if (!path.startsWith(prefix)) {
            throw new EntityNotFoundException("Маршрут не найден.");
        }
        String remainder = path.substring(prefix.length());
        if (remainder.contains("/")) {
            throw new EntityNotFoundException("Маршрут не найден.");
        }
        return inputValidator.parsePositiveId(remainder, "ID");
    }

    protected Map<String, String> parseQueryParams(URI uri) {
        Map<String, String> params = new HashMap<>();
        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            if (pair.isBlank()) {
                continue;
            }
            int equalsIndex = pair.indexOf('=');
            if (equalsIndex < 0) {
                String key = URLDecoder.decode(pair, StandardCharsets.UTF_8);
                params.put(key, "");
            } else {
                String key = URLDecoder.decode(pair.substring(0, equalsIndex), StandardCharsets.UTF_8);
                String value = URLDecoder.decode(pair.substring(equalsIndex + 1), StandardCharsets.UTF_8);
                params.put(key, value);
            }
        }
        return params;
    }

    protected void sendJson(HttpExchange exchange, int status, Object data) throws IOException {
        writeJsonResponse(exchange, status, JsonUtil.toJson(data));
    }

    protected void sendMessage(HttpExchange exchange, int status, String message) throws IOException {
        JsonObject object = new JsonObject();
        object.addProperty("message", message);
        writeJsonResponse(exchange, status, JsonUtil.toJson(object));
    }

    protected void sendError(HttpExchange exchange, int status, String errorMessage) throws IOException {
        writeJsonResponse(exchange, status, JsonUtil.errorJson(errorMessage));
    }

    protected void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendError(exchange, 405, "HTTP-метод не поддерживается для данного маршрута.");
    }

    private void writeJsonResponse(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", JSON_CONTENT_TYPE);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}
