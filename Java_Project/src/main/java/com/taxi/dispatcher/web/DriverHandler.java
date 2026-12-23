package com.taxi.dispatcher.web;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.taxi.dispatcher.dao.DriverDao;
import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.model.Driver;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.util.List;

public final class DriverHandler extends BaseApiHandler {
    private static final String BASE_PATH = "/api/drivers";

    private final DriverDao driverDao;

    public DriverHandler(DriverDao driverDao, InputValidator inputValidator) {
        super(inputValidator);
        this.driverDao = driverDao;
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
            sendJson(exchange, 200, driverDao.findById(id));
            return;
        }
        List<Driver> drivers = driverDao.findAll();
        sendJson(exchange, 200, drivers);
    }

    private void handlePost(HttpExchange exchange, Integer id) throws IOException {
        if (id != null) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Driver driver = parseAndValidateDriver(readJsonBody(exchange), null);
        Driver created = driverDao.create(driver);
        sendJson(exchange, 201, created);
    }

    private void handlePut(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для обновления водителя укажите идентификатор в адресе запроса.");
        }
        Driver driver = parseAndValidateDriver(readJsonBody(exchange), id);
        driverDao.update(driver);
        sendJson(exchange, 200, driverDao.findById(id));
    }

    private void handleDelete(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для удаления водителя укажите идентификатор в адресе запроса.");
        }
        driverDao.delete(id);
        sendMessage(exchange, 200, "Водитель удален.");
    }

    private Driver parseAndValidateDriver(JsonObject json, Integer id) {
        String fullName = inputValidator.validateRequiredText(
                getFieldAsString(json, "fullName"),
                "ФИО",
                150
        );
        String phone = inputValidator.validatePhone(getFieldAsString(json, "phone"));
        String carModel = inputValidator.validateRequiredText(
                getFieldAsString(json, "carModel"),
                "Модель автомобиля",
                100
        );
        String licensePlate = inputValidator.validateLicensePlate(getFieldAsString(json, "licensePlate"));
        boolean active = inputValidator.parseBoolean(getFieldAsString(json, "active"), "Активен");

        return new Driver(id, fullName, phone, carModel, licensePlate, active);
    }
}
