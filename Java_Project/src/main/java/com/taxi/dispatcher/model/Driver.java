package com.taxi.dispatcher.model;

public class Driver {
    private Integer id;
    private String fullName;
    private String phone;
    private String carModel;
    private String licensePlate;
    private boolean active;

    public Driver() {
    }

    public Driver(Integer id, String fullName, String phone, String carModel, String licensePlate, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.carModel = carModel;
        this.licensePlate = licensePlate;
        this.active = active;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCarModel() {
        return carModel;
    }

    public void setCarModel(String carModel) {
        this.carModel = carModel;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public void setLicensePlate(String licensePlate) {
        this.licensePlate = licensePlate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
