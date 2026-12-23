DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS clients;
DROP TABLE IF EXISTS drivers;
DROP TABLE IF EXISTS tariffs;

CREATE TABLE tariffs (
    id           SERIAL         PRIMARY KEY,
    name         VARCHAR(100)   UNIQUE NOT NULL,
    base_price   NUMERIC(10, 2) NOT NULL CHECK (base_price >= 0),
    price_per_km NUMERIC(10, 2) NOT NULL CHECK (price_per_km >= 0),
    description  VARCHAR(255)
);

CREATE TABLE drivers (
    id            SERIAL       PRIMARY KEY,
    full_name     VARCHAR(150) NOT NULL,
    phone         VARCHAR(20)  UNIQUE NOT NULL,
    car_model     VARCHAR(100) NOT NULL,
    license_plate VARCHAR(20)  UNIQUE NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE clients (
    id        SERIAL       PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    phone     VARCHAR(20)  UNIQUE NOT NULL
);

CREATE TABLE orders (
    id              SERIAL         PRIMARY KEY,
    client_id       INT            NOT NULL REFERENCES clients(id) ON DELETE RESTRICT,
    driver_id       INT            NOT NULL REFERENCES drivers(id) ON DELETE RESTRICT,
    tariff_id       INT            NOT NULL REFERENCES tariffs(id) ON DELETE RESTRICT,
    pickup_address  VARCHAR(255)   NOT NULL,
    dropoff_address VARCHAR(255)   NOT NULL,
    cost            NUMERIC(10, 2) NOT NULL CHECK (cost > 0),
    status          VARCHAR(20)    NOT NULL CHECK (status IN ('NEW', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    created_at      TIMESTAMP      NOT NULL
);
