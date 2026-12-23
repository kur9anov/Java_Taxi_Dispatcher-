package com.taxi.dispatcher.web;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.taxi.dispatcher.dao.ClientDao;
import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.model.Client;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.util.List;

public final class ClientHandler extends BaseApiHandler {
    private static final String BASE_PATH = "/api/clients";

    private final ClientDao clientDao;

    public ClientHandler(ClientDao clientDao, InputValidator inputValidator) {
        super(inputValidator);
        this.clientDao = clientDao;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        Integer id = extractOptionalId(exchange, BASE_PATH);

        switch (method) {
            case "GET" -> handleGet(exchange, id);
            case "POST" -> handlePost(exchange, id);
            case "PUT" -> handlePut(exchange, id);
            case "DELETE" -> handleDelete(exchange, id);
            default -> sendMethodNotAllowed(exchange);
        }
    }

    private void handleGet(HttpExchange exchange, Integer id) throws IOException {
        if (id != null) {
            sendJson(exchange, 200, clientDao.findById(id));
            return;
        }
        List<Client> clients = clientDao.findAll();
        sendJson(exchange, 200, clients);
    }

    private void handlePost(HttpExchange exchange, Integer id) throws IOException {
        if (id != null) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Client client = parseAndValidateClient(readJsonBody(exchange), null);
        Client created = clientDao.create(client);
        sendJson(exchange, 201, created);
    }

    private void handlePut(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для обновления клиента укажите идентификатор в адресе запроса.");
        }
        Client client = parseAndValidateClient(readJsonBody(exchange), id);
        clientDao.update(client);
        sendJson(exchange, 200, clientDao.findById(id));
    }

    private void handleDelete(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для удаления клиента укажите идентификатор в адресе запроса.");
        }
        clientDao.delete(id);
        sendMessage(exchange, 200, "Клиент удален.");
    }

    private Client parseAndValidateClient(JsonObject json, Integer id) {
        String fullName = inputValidator.validateRequiredText(
                getFieldAsString(json, "fullName"),
                "ФИО",
                150
        );
        String phone = inputValidator.validatePhone(getFieldAsString(json, "phone"));

        return new Client(id, fullName, phone);
    }
}
