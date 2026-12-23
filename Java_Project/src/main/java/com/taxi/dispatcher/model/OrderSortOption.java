package com.taxi.dispatcher.model;

public enum OrderSortOption {
    CREATED_AT_DESC("Дата: сначала новые"),
    CREATED_AT_ASC("Дата: сначала старые"),
    COST_ASC("Стоимость: по возрастанию"),
    COST_DESC("Стоимость: по убыванию");

    private final String displayName;

    OrderSortOption(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
