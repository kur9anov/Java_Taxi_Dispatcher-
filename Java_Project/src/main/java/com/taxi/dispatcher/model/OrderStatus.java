package com.taxi.dispatcher.model;

public enum OrderStatus {
    NEW("Новый"),
    ASSIGNED("Назначен"),
    IN_PROGRESS("В пути"),
    COMPLETED("Завершен"),
    CANCELLED("Отменен");

    private final String displayName;

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static OrderStatus fromDbValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Пустой статус заказа в базе данных.");
        }
        return OrderStatus.valueOf(value.trim());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
