package com.taxi.dispatcher.web;

import com.sun.net.httpserver.HttpServer;
import com.taxi.dispatcher.dao.ClientDao;
import com.taxi.dispatcher.dao.DriverDao;
import com.taxi.dispatcher.dao.OrderDao;
import com.taxi.dispatcher.dao.TariffDao;
import com.taxi.dispatcher.validation.InputValidator;

import java.io.IOException;
import java.net.InetSocketAddress;

public final class WebServer {
    private final int port;
    private final OrderDao orderDao;
    private final DriverDao driverDao;
    private final TariffDao tariffDao;
    private final ClientDao clientDao;
    private final InputValidator inputValidator;

    public WebServer(int port,
                     OrderDao orderDao,
                     DriverDao driverDao,
                     TariffDao tariffDao,
                     ClientDao clientDao,
                     InputValidator inputValidator) {
        this.port = port;
        this.orderDao = orderDao;
        this.driverDao = driverDao;
        this.tariffDao = tariffDao;
        this.clientDao = clientDao;
        this.inputValidator = inputValidator;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/orders", new OrderHandler(orderDao, inputValidator));
        server.createContext("/api/drivers", new DriverHandler(driverDao, inputValidator));
        server.createContext("/api/tariffs", new TariffHandler(tariffDao, inputValidator));
        server.createContext("/api/clients", new ClientHandler(clientDao, inputValidator));
        server.createContext("/", new StaticFileHandler());
        server.setExecutor(null);
        server.start();
    }
}
