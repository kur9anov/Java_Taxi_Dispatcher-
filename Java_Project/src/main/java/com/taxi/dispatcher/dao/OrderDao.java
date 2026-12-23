package com.taxi.dispatcher.dao;

import com.taxi.dispatcher.config.DatabaseConfig;
import com.taxi.dispatcher.exception.EntityNotFoundException;
import com.taxi.dispatcher.model.Order;
import com.taxi.dispatcher.model.OrderSortOption;
import com.taxi.dispatcher.model.OrderStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderDao {
    private static final String BASE_SELECT_SQL =
            "SELECT o.id, o.client_id, c.full_name AS client_name, "
                    + "o.driver_id, d.full_name AS driver_name, "
                    + "o.tariff_id, t.name AS tariff_name, "
                    + "o.pickup_address, o.dropoff_address, o.cost, o.status, o.created_at "
                    + "FROM orders o "
                    + "JOIN clients c ON c.id = o.client_id "
                    + "JOIN drivers d ON d.id = o.driver_id "
                    + "JOIN tariffs t ON t.id = o.tariff_id ";

    private static final String SELECT_BY_ID_SQL = BASE_SELECT_SQL + "WHERE o.id = ?";

    private static final String INSERT_SQL =
            "INSERT INTO orders (client_id, driver_id, tariff_id, pickup_address, dropoff_address, "
                    + "cost, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";

    private static final String UPDATE_SQL =
            "UPDATE orders SET client_id = ?, driver_id = ?, tariff_id = ?, pickup_address = ?, "
                    + "dropoff_address = ?, cost = ?, status = ?, created_at = ? WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM orders WHERE id = ?";

    private static final String UNIQUE_ERROR = "Запись заказа с такими данными уже существует.";
    private static final String FK_ERROR =
            "Выбранный клиент, водитель или тариф не найден в базе данных.";

    private final DatabaseConfig databaseConfig;

    public OrderDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public List<Order> findAll() {
        return searchOrders(null, null, null, null, null, null, OrderSortOption.CREATED_AT_DESC);
    }

    public List<Order> searchOrders(String addressQuery,
                                    OrderStatus status,
                                    Integer tariffId,
                                    Integer driverId,
                                    LocalDate dateFrom,
                                    LocalDate dateTo,
                                    OrderSortOption sortOption) {
        StringBuilder sql = new StringBuilder(BASE_SELECT_SQL);
        sql.append("WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();

        if (addressQuery != null && !addressQuery.isBlank()) {
            sql.append(" AND (o.pickup_address ILIKE ? OR o.dropoff_address ILIKE ?)");
            String pattern = "%" + addressQuery.trim() + "%";
            parameters.add(pattern);
            parameters.add(pattern);
        }
        if (status != null) {
            sql.append(" AND o.status = ?");
            parameters.add(status.name());
        }
        if (tariffId != null) {
            sql.append(" AND o.tariff_id = ?");
            parameters.add(tariffId);
        }
        if (driverId != null) {
            sql.append(" AND o.driver_id = ?");
            parameters.add(driverId);
        }
        if (dateFrom != null) {
            sql.append(" AND o.created_at >= ?");
            parameters.add(Timestamp.valueOf(dateFrom.atStartOfDay()));
        }
        if (dateTo != null) {
            sql.append(" AND o.created_at <= ?");
            parameters.add(Timestamp.valueOf(dateTo.atTime(23, 59, 59)));
        }

        OrderSortOption effectiveSort = sortOption == null ? OrderSortOption.CREATED_AT_DESC : sortOption;
        sql.append(" ").append(resolveOrderByClause(effectiveSort));

        List<Order> orders = new ArrayList<>();
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bindParameters(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    orders.add(mapRow(resultSet));
                }
            }
            return orders;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось загрузить список заказов.",
                    UNIQUE_ERROR,
                    FK_ERROR
            );
        }
    }

    public Order findById(int id) {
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
                    "Не удалось получить заказ по идентификатору " + id + ".",
                    UNIQUE_ERROR,
                    FK_ERROR
            );
        }
        throw new EntityNotFoundException("Заказ с ID " + id + " не найден.");
    }

    public Order create(Order order) {
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            bindOrderFields(statement, order);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    order.setId(resultSet.getInt("id"));
                }
            }
            return order;
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось создать заказ.",
                    UNIQUE_ERROR,
                    FK_ERROR
            );
        }
    }

    public void update(Order order) {
        int updatedRows;
        try (Connection connection = databaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindOrderFields(statement, order);
            statement.setInt(9, order.getId());
            updatedRows = statement.executeUpdate();
        } catch (SQLException ex) {
            throw SqlErrorTranslator.translate(
                    ex,
                    "Не удалось обновить заказ.",
                    UNIQUE_ERROR,
                    FK_ERROR
            );
        }
        if (updatedRows == 0) {
            throw new EntityNotFoundException("Заказ с ID " + order.getId() + " не найден.");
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
                    "Не удалось удалить заказ.",
                    UNIQUE_ERROR,
                    FK_ERROR
            );
        }
        if (deletedRows == 0) {
            throw new EntityNotFoundException("Заказ с ID " + id + " не найден.");
        }
    }

    private String resolveOrderByClause(OrderSortOption sortOption) {
        return switch (sortOption) {
            case CREATED_AT_DESC -> "ORDER BY o.created_at DESC, o.id DESC";
            case CREATED_AT_ASC -> "ORDER BY o.created_at ASC, o.id ASC";
            case COST_ASC -> "ORDER BY o.cost ASC, o.id ASC";
            case COST_DESC -> "ORDER BY o.cost DESC, o.id DESC";
        };
    }

    private void bindParameters(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            Object param = parameters.get(i);
            int index = i + 1;
            if (param instanceof String text) {
                statement.setString(index, text);
            } else if (param instanceof Integer number) {
                statement.setInt(index, number);
            } else if (param instanceof Timestamp timestamp) {
                statement.setTimestamp(index, timestamp);
            } else {
                statement.setObject(index, param);
            }
        }
    }

    private void bindOrderFields(PreparedStatement statement, Order order) throws SQLException {
        statement.setInt(1, order.getClientId());
        statement.setInt(2, order.getDriverId());
        statement.setInt(3, order.getTariffId());
        statement.setString(4, order.getPickupAddress());
        statement.setString(5, order.getDropoffAddress());
        statement.setBigDecimal(6, order.getCost());
        statement.setString(7, order.getStatus().name());
        statement.setTimestamp(8, Timestamp.valueOf(order.getCreatedAt()));
    }

    private Order mapRow(ResultSet resultSet) throws SQLException {
        Order order = new Order();
        order.setId(resultSet.getInt("id"));
        order.setClientId(resultSet.getInt("client_id"));
        order.setClientName(resultSet.getString("client_name"));
        order.setDriverId(resultSet.getInt("driver_id"));
        order.setDriverName(resultSet.getString("driver_name"));
        order.setTariffId(resultSet.getInt("tariff_id"));
        order.setTariffName(resultSet.getString("tariff_name"));
        order.setPickupAddress(resultSet.getString("pickup_address"));
        order.setDropoffAddress(resultSet.getString("dropoff_address"));
        order.setCost(resultSet.getBigDecimal("cost"));
        order.setStatus(OrderStatus.fromDbValue(resultSet.getString("status")));
        order.setCreatedAt(resultSet.getTimestamp("created_at").toLocalDateTime());
        return order;
    }
}
