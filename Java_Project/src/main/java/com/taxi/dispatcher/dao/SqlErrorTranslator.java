package com.taxi.dispatcher.dao;

import com.taxi.dispatcher.exception.DataAccessException;

import java.sql.SQLException;

final class SqlErrorTranslator {
    private static final String RESTRICT_VIOLATION = "23001";
    private static final String FOREIGN_KEY_VIOLATION = "23503";
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String CHECK_VIOLATION = "23514";

    private SqlErrorTranslator() {
    }

    static DataAccessException translate(SQLException ex,
                                         String defaultMessage,
                                         String uniqueMessage,
                                         String foreignKeyMessage) {
        String sqlState = ex.getSQLState();
        if (sqlState != null) {
            if (sqlState.startsWith("08")) {
                return new DataAccessException(
                        "Нет соединения с сервером PostgreSQL. Проверьте запуск БД и файл config.properties.",
                        ex,
                        false
                );
            }
            if (FOREIGN_KEY_VIOLATION.equals(sqlState) || RESTRICT_VIOLATION.equals(sqlState)) {
                return new DataAccessException(foreignKeyMessage, ex, true);
            }
            if (UNIQUE_VIOLATION.equals(sqlState)) {
                return new DataAccessException(uniqueMessage, ex, true);
            }
            if (CHECK_VIOLATION.equals(sqlState)) {
                return new DataAccessException("Введенные данные нарушают ограничения базы данных.", ex, false);
            }
        }
        return new DataAccessException(defaultMessage, ex, false);
    }
}
