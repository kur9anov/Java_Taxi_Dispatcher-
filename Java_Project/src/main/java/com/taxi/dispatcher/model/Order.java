package com.taxi.dispatcher.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {
    private Integer id;
    private Integer clientId;
    private String clientName;
    private Integer driverId;
    private String driverName;
    private Integer tariffId;
    private String tariffName;
    private String pickupAddress;
    private String dropoffAddress;
    private BigDecimal cost;
    private OrderStatus status;
    private LocalDateTime createdAt;

    public Order() {
    }

    public Order(Integer id,
                 Integer clientId,
                 Integer driverId,
                 Integer tariffId,
                 String pickupAddress,
                 String dropoffAddress,
                 BigDecimal cost,
                 OrderStatus status,
                 LocalDateTime createdAt) {
        this.id = id;
        this.clientId = clientId;
        this.driverId = driverId;
        this.tariffId = tariffId;
        this.pickupAddress = pickupAddress;
        this.dropoffAddress = dropoffAddress;
        this.cost = cost;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public Integer getDriverId() {
        return driverId;
    }

    public void setDriverId(Integer driverId) {
        this.driverId = driverId;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public Integer getTariffId() {
        return tariffId;
    }

    public void setTariffId(Integer tariffId) {
        this.tariffId = tariffId;
    }

    public String getTariffName() {
        return tariffName;
    }

    public void setTariffName(String tariffName) {
        this.tariffName = tariffName;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public String getDropoffAddress() {
        return dropoffAddress;
    }

    public void setDropoffAddress(String dropoffAddress) {
        this.dropoffAddress = dropoffAddress;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
