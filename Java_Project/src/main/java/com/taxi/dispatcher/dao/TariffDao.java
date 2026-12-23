package com.taxi.dispatcher.dao;

import com.taxi.dispatcher.config.DatabaseConfig;
import com.taxi.dispatcher.exception.EntityNotFoundException;
import com.taxi.dispatcher.model.Tariff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TariffDao {
    private static final String SELECT_ALL_SQL =
            "SELECT id, name, base_price, price_per_km, description FROM tariffs ORDER BY id ASC";
    private static final String SELECT_BY_ID_SQL =
            "SELECT id, name, base_price, price_per_km, description FROM tariffs WHERE id = ?";
    private static final String INSERT_SQL =
            "INSERT INTO tariffs (name, base_price, price_per_km, description) VALUES (?, ?, ?, ?) RETURNING id";
    private static final String UPDATE_SQL =
            "UPDATE tariffs SET name = ?, base_price = ?, price_per_km = ?, description = ? WHERE id = ?";
    private static final String DELETE_SQL =
            "DELETE FROM tariffs WHERE id = ?";

    private static final String UNIQUE_ERROR = "Тариф с таким названием уже существует.";
    private static final String FK_DELETE_ERROR =
            "Нельзя удалить тариф, так как он используется в существующих заказах.";

    private final DatabaseConfig databaseConfig;

    public TariffDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public List<Tariff> findAll() {
        List<Tariff> tariffs = new ArrayList<>();
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tariffs.add(mapRow(resultSet));
            }
            return tariffs;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось загрузить список тарифов.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public Tariff findById(int id) {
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
                    "Не удалось получить тариф по идентификатору " + id + ".",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        throw new EntityNotFoundException("Тариф с ID " + id + " не найден.");
    }

    public Tariff create(Tariff tariff) {
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            bindStatement(statement, tariff);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    tariff.setId(resultSet.getInt("id"));
                }
            }
            return tariff;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось добавить тариф.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public void update(Tariff tariff) {
        int updatedRows;
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindStatement(statement, tariff);
            statement.setInt(5, tariff.getId());
            updatedRows = statement.executeUpdate();
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось обновить тариф.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (updatedRows == 0) {
            throw new EntityNotFoundException("Тариф с ID " + tariff.getId() + " не найден.");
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
                    "Не удалось удалить тариф.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (deletedRows == 0) {
            throw new EntityNotFoundException("Тариф с ID " + id + " не найден.");
        }
    }

    private void bindStatement(PreparedStatement statement, Tariff tariff) throws SQLException {
        statement.setString(1, tariff.getName());
        statement.setBigDecimal(2, tariff.getBasePrice());
        statement.setBigDecimal(3, tariff.getPricePerKm());
        statement.setString(4, tariff.getDescription());
    }

    private Tariff mapRow(ResultSet resultSet) throws SQLException {
        Tariff tariff = new Tariff();
        tariff.setId(resultSet.getInt("id"));
        tariff.setName(resultSet.getString("name"));
        tariff.setBasePrice(resultSet.getBigDecimal("base_price"));
        tariff.setPricePerKm(resultSet.getBigDecimal("price_per_km"));
        tariff.setDescription(resultSet.getString("description"));
        return tariff;
    }
}
