package com.taxi.dispatcher.web;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.taxi.dispatcher.dao.TariffDao;
import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.model.Tariff;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public final class TariffHandler extends BaseApiHandler {
    private static final String BASE_PATH = "/api/tariffs";

    private final TariffDao tariffDao;

    public TariffHandler(TariffDao tariffDao, InputValidator inputValidator) {
        super(inputValidator);
        this.tariffDao = tariffDao;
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
            sendJson(exchange, 200, tariffDao.findById(id));
            return;
        }
        List<Tariff> tariffs = tariffDao.findAll();
        sendJson(exchange, 200, tariffs);
    }

    private void handlePost(HttpExchange exchange, Integer id) throws IOException {
        if (id != null) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Tariff tariff = parseAndValidateTariff(readJsonBody(exchange), null);
        Tariff created = tariffDao.create(tariff);
        sendJson(exchange, 201, created);
    }

    private void handlePut(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для обновления тарифа укажите идентификатор в адресе запроса.");
        }
        Tariff tariff = parseAndValidateTariff(readJsonBody(exchange), id);
        tariffDao.update(tariff);
        sendJson(exchange, 200, tariffDao.findById(id));
    }

    private void handleDelete(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для удаления тарифа укажите идентификатор в адресе запроса.");
        }
        tariffDao.delete(id);
        sendMessage(exchange, 200, "Тариф удален.");
    }

    private Tariff parseAndValidateTariff(JsonObject json, Integer id) {
        String name = inputValidator.validateRequiredText(
                getFieldAsString(json, "name"),
                "Название",
                100
        );
        BigDecimal basePrice = inputValidator.parseNonNegativeAmount(
                getFieldAsString(json, "basePrice"),
                "Стоимость подачи"
        );
        BigDecimal pricePerKm = inputValidator.parseNonNegativeAmount(
                getFieldAsString(json, "pricePerKm"),
                "Цена за км"
        );
        String description = inputValidator.validateOptionalText(
                getFieldAsString(json, "description"),
                "Описание",
                255
        );

        return new Tariff(id, name, basePrice, pricePerKm, description);
    }
}
