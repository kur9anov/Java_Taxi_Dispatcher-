package com.taxi.dispatcher.web;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.taxi.dispatcher.dao.OrderDao;
import com.taxi.dispatcher.exception.ValidationException;
import com.taxi.dispatcher.model.Order;
import com.taxi.dispatcher.model.OrderSortOption;
import com.taxi.dispatcher.model.OrderStatus;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class OrderHandler extends BaseApiHandler {
    private static final String BASE_PATH = "/api/orders";

    private final OrderDao orderDao;

    public OrderHandler(OrderDao orderDao, InputValidator inputValidator) {
        super(inputValidator);
        this.orderDao = orderDao;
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
            Order order = orderDao.findById(id);
            sendJson(exchange, 200, order);
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI());
        String address = params.get("address");
        OrderStatus status = inputValidator.parseOptionalOrderStatus(params.get("status"));
        Integer tariffId = inputValidator.parseOptionalId(params.get("tariffId"), "Тариф");
        Integer driverId = inputValidator.parseOptionalId(params.get("driverId"), "Водитель");
        LocalDate dateFrom = inputValidator.parseOptionalDate(params.get("dateFrom"), "Дата с");
        LocalDate dateTo = inputValidator.parseOptionalDate(params.get("dateTo"), "Дата по");
        inputValidator.validateDateRange(dateFrom, dateTo);
        OrderSortOption sortOption = inputValidator.parseSortOption(params.get("sort"));

        List<Order> orders = orderDao.searchOrders(
                address,
                status,
                tariffId,
                driverId,
                dateFrom,
                dateTo,
                sortOption
        );
        sendJson(exchange, 200, orders);
    }

    private void handlePost(HttpExchange exchange, Integer id) throws IOException {
        if (id != null) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Order order = parseAndValidateOrder(readJsonBody(exchange), null);
        Order created = orderDao.create(order);
        Order loaded = orderDao.findById(created.getId());
        sendJson(exchange, 201, loaded);
    }

    private void handlePut(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для обновления заказа укажите идентификатор в адресе запроса.");
        }
        Order order = parseAndValidateOrder(readJsonBody(exchange), id);
        orderDao.update(order);
        Order loaded = orderDao.findById(id);
        sendJson(exchange, 200, loaded);
    }

    private void handleDelete(HttpExchange exchange, Integer id) throws IOException {
        if (id == null) {
            throw new ValidationException("Для удаления заказа укажите идентификатор в адресе запроса.");
        }
        orderDao.delete(id);
        sendMessage(exchange, 200, "Заказ удален.");
    }

    private Order parseAndValidateOrder(JsonObject json, Integer id) {
        int clientId = inputValidator.parsePositiveId(getFieldAsString(json, "clientId"), "Клиент");
        int driverId = inputValidator.parsePositiveId(getFieldAsString(json, "driverId"), "Водитель");
        int tariffId = inputValidator.parsePositiveId(getFieldAsString(json, "tariffId"), "Тариф");
        String pickupAddress = inputValidator.validateRequiredText(
                getFieldAsString(json, "pickupAddress"),
                "Адрес подачи",
                255
        );
        String dropoffAddress = inputValidator.validateRequiredText(
                getFieldAsString(json, "dropoffAddress"),
                "Адрес назначения",
                255
        );
        BigDecimal cost = inputValidator.parsePositiveAmount(getFieldAsString(json, "cost"), "Стоимость");
        OrderStatus status = inputValidator.parseOrderStatus(getFieldAsString(json, "status"));
        LocalDateTime createdAt = inputValidator.parseDateTime(
                getFieldAsString(json, "createdAt"),
                "Дата и время"
        );

        return new Order(id, clientId, driverId, tariffId, pickupAddress, dropoffAddress, cost, status, createdAt);
    }
}
