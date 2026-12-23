package com.taxi.dispatcher.config;

import com.taxi.dispatcher.exception.DispatcherException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConfig {
    private static final int DEFAULT_PORT = 8080;

    private final String url;
    private final String user;
    private final String password;
    private final int serverPort;

    public DatabaseConfig(String configFilePath) {
        Path path = Path.of(configFilePath);
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new DispatcherException(
                    "Не найден файл конфигурации \"" + configFilePath + "\". "
                            + "Скопируйте config.properties.example в config.properties "
                            + "и укажите параметры подключения к PostgreSQL."
            );
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException ex) {
            throw new DispatcherException(
                    "Не удалось прочитать файл конфигурации \"" + configFilePath + "\": " + ex.getMessage(),
                    ex
            );
        }

        this.url = readRequiredProperty(properties, "db.url");
        this.user = readRequiredProperty(properties, "db.user");
        String loadedPassword = properties.getProperty("db.password");
        if (loadedPassword == null) {
            throw new DispatcherException("В файле config.properties отсутствует обязательный параметр db.password.");
        }
        this.password = loadedPassword;
        this.serverPort = readPort(properties);
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public int getServerPort() {
        return serverPort;
    }

    private String readRequiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new DispatcherException(
                    "В файле config.properties отсутствует или не заполнен параметр " + key + "."
            );
        }
        return value.trim();
    }

    private int readPort(Properties properties) {
        String value = properties.getProperty("server.port");
        if (value == null || value.isBlank()) {
            return DEFAULT_PORT;
        }
        try {
            int port = Integer.parseInt(value.trim());
            if (port < 1 || port > 65535) {
                throw new DispatcherException("Параметр server.port должен быть в диапазоне от 1 до 65535.");
            }
            return port;
        } catch (NumberFormatException ex) {
            throw new DispatcherException("Параметр server.port должен быть целым числом.", ex);
        }
    }
}
