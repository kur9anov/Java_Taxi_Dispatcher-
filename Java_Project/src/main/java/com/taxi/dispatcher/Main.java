package com.taxi.dispatcher;

import com.taxi.dispatcher.config.DatabaseConfig;
import com.taxi.dispatcher.dao.ClientDao;
import com.taxi.dispatcher.dao.DriverDao;
import com.taxi.dispatcher.dao.OrderDao;
import com.taxi.dispatcher.dao.TariffDao;
import com.taxi.dispatcher.exception.DispatcherException;
import com.taxi.dispatcher.validation.InputValidator;
import com.taxi.dispatcher.web.WebServer;

import java.io.IOException;
import java.util.logging.Logger;

public class Main {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());
    private static final String CONFIG_FILE = "config.properties";

    public static void main(String[] args) {
        try {
            DatabaseConfig databaseConfig = new DatabaseConfig(CONFIG_FILE);
            InputValidator inputValidator = new InputValidator();
            TariffDao tariffDao = new TariffDao(databaseConfig);
            DriverDao driverDao = new DriverDao(databaseConfig);
            ClientDao clientDao = new ClientDao(databaseConfig);
            OrderDao orderDao = new OrderDao(databaseConfig);

            int port = databaseConfig.getServerPort();
            WebServer webServer = new WebServer(
                    port,
                    orderDao,
                    driverDao,
                    tariffDao,
                    clientDao,
                    inputValidator
            );
            webServer.start();
            LOGGER.info("Веб-приложение запущено: http://localhost:" + port);
        } catch (DispatcherException ex) {
            LOGGER.severe(ex.getMessage());
            System.exit(1);
        } catch (IOException ex) {
            LOGGER.severe("Не удалось запустить встроенный HTTP-сервер: " + ex.getMessage());
            System.exit(1);
        }
    }
}
