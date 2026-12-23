package com.taxi.dispatcher.model;

import java.math.BigDecimal;

public class Tariff {
    private Integer id;
    private String name;
    private BigDecimal basePrice;
    private BigDecimal pricePerKm;
    private String description;

    public Tariff() {
    }

    public Tariff(Integer id, String name, BigDecimal basePrice, BigDecimal pricePerKm, String description) {
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
        this.pricePerKm = pricePerKm;
        this.description = description;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public BigDecimal getPricePerKm() {
        return pricePerKm;
    }

    public void setPricePerKm(BigDecimal pricePerKm) {
        this.pricePerKm = pricePerKm;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
