package com.taxi.dispatcher.dao;

import com.taxi.dispatcher.config.DatabaseConfig;
import com.taxi.dispatcher.exception.EntityNotFoundException;
import com.taxi.dispatcher.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClientDao {
    private static final String SELECT_ALL_SQL =
            "SELECT id, full_name, phone FROM clients ORDER BY id ASC";
    private static final String SELECT_BY_ID_SQL =
            "SELECT id, full_name, phone FROM clients WHERE id = ?";
    private static final String INSERT_SQL =
            "INSERT INTO clients (full_name, phone) VALUES (?, ?) RETURNING id";
    private static final String UPDATE_SQL =
            "UPDATE clients SET full_name = ?, phone = ? WHERE id = ?";
    private static final String DELETE_SQL =
            "DELETE FROM clients WHERE id = ?";

    private static final String UNIQUE_ERROR = "Клиент с таким номером телефона уже существует.";
    private static final String FK_DELETE_ERROR =
            "Нельзя удалить клиента, так как для него оформлены существующие заказы.";

    private final DatabaseConfig databaseConfig;

    public ClientDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public List<Client> findAll() {
        List<Client> clients = new ArrayList<>();
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                clients.add(mapRow(resultSet));
            }
            return clients;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось загрузить список клиентов.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public Client findById(int id) {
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
                    "Не удалось получить клиента по идентификатору " + id + ".",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        throw new EntityNotFoundException("Клиент с ID " + id + " не найден.");
    }

    public Client create(Client client) {
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setString(1, client.getFullName());
            statement.setString(2, client.getPhone());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    client.setId(resultSet.getInt("id"));
                }
            }
            return client;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось добавить клиента.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
    }

    public void update(Client client) {
        int updatedRows;
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            statement.setString(1, client.getFullName());
            statement.setString(2, client.getPhone());
            statement.setInt(3, client.getId());
            updatedRows = statement.executeUpdate();
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось обновить данные клиента.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (updatedRows == 0) {
            throw new EntityNotFoundException("Клиент с ID " + client.getId() + " не найден.");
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
                    "Не удалось удалить клиента.",
                    UNIQUE_ERROR,
                    FK_DELETE_ERROR
            );
        }
        if (deletedRows == 0) {
            throw new EntityNotFoundException("Клиент с ID " + id + " не найден.");
        }
    }

    private Client mapRow(ResultSet resultSet) throws SQLException {
        Client client = new Client();
        client.setId(resultSet.getInt("id"));
        client.setFullName(resultSet.getString("full_name"));
        client.setPhone(resultSet.getString("phone"));
        return client;
    }
}
