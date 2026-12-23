package com.taxi.dispatcher.dao;

import com.taxi.dispatcher.config.DatabaseConfig;
import com.taxi.dispatcher.exception.EntityNotFoundException;
import com.taxi.dispatcher.model.Driver;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DriverDao {
    private static final String SELECT_ALL_SQL =
            "SELECT id, full_name, phone, car_model, license_plate, is_active FROM drivers ORDER BY id ASC";
    private static final String SELECT_BY_ID_SQL =
            "SELECT id, full_name, phone, car_model, license_plate, is_active FROM drivers WHERE id = ?";
    private static final String INSERT_SQL =
            "INSERT INTO drivers (full_name, phone, car_model, license_plate, is_active) "
                    + "VALUES (?, ?, ?, ?, ?) RETURNING id";
    private static final String UPDATE_SQL =
            "UPDATE drivers SET full_name = ?, phone = ?, car_model = ?, license_plate = ?, is_active = ? "
                    + "WHERE id = ?";
    private static final String DELETE_SQL =
            "DELETE FROM drivers WHERE id = ?";

    private static final String UNIQUE_ERROR = "Водитель с таким телефоном или госномером уже существует.";
    private static final String FK_DELETE_ERROR =
            "Нельзя удалить водителя, так как он назначен в существующих заказах.";

    private final DatabaseConfig databaseConfig;

    public DriverDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public List<Driver> findAll() {
        List<Driver> drivers = new ArrayList<>();
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                drivers.add(mapRow(resultSet));
            }
            return drivers;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось загрузить список водителей.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public Driver findById(int id) {
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID_SQL)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось получить водителя по идентификатору " + id + ".",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        throw new EntityNotFoundException("Водитель с ID " + id + " не найден.");
    }

    public Driver create(Driver driver) {
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            bindStatement(statement, driver);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    driver.setId(resultSet.getInt("id"));
                }
            }
            return driver;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось добавить водителя.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public void update(Driver driver) {
        int updatedRows;
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindStatement(statement, driver);
            statement.setInt(6, driver.getId());
            updatedRows = statement.executeUpdate();
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось обновить данные водителя.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (updatedRows == 0) {
            throw new EntityNotFoundException("Водитель с ID " + driver.getId() + " не найден.");
        }
    }

    public void delete(int id) {
        int deletedRows;
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
            statement.setInt(1, id);
            deletedRows = statement.executeUpdate();
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось удалить водителя.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (deletedRows == 0) {
            throw new EntityNotFoundException("Водитель с ID " + id + " не найден.");
        }
    }

    private void bindStatement(PreparedStatement statement, Driver driver) throws SQLException {
        statement.setString(1, driver.getFullName());
        statement.setString(2, driver.getPhone());
        statement.setString(3, driver.getCarModel());
        statement.setString(4, driver.getLicensePlate());
        statement.setBoolean(5, driver.isActive());
    }

    private Driver mapRow(ResultSet resultSet) throws SQLException {
        Driver driver = new Driver();
        driver.setId(resultSet.getInt("id"));
        driver.setFullName(resultSet.getString("full_name"));
        driver.setPhone(resultSet.getString("phone"));
        driver.setCarModel(resultSet.getString("car_model"));
        driver.setLicensePlate(resultSet.getString("license_plate"));
        driver.setActive(resultSet.getBoolean("is_active"));
        return driver;
    }
}
