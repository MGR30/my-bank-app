CREATE SCHEMA IF NOT EXISTS accounts;
CREATE SCHEMA IF NOT EXISTS cash;
CREATE SCHEMA IF NOT EXISTS transfer;
CREATE SCHEMA IF NOT EXISTS notifications;

CREATE TABLE IF NOT EXISTS accounts.accounts (
    login VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    birthdate DATE NOT NULL,
    sum INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS accounts.transfers (
    request_id VARCHAR(64) PRIMARY KEY,
    from_login VARCHAR(255) NOT NULL,
    to_login VARCHAR(255) NOT NULL,
    amount INTEGER NOT NULL
);

INSERT INTO accounts.accounts (login, name, birthdate, sum) VALUES
    ('ivanov', 'Иванов Иван', DATE '1990-01-01', 1000),
    ('petrov', 'Петров Пётр', DATE '1995-05-05', 500),
    ('sidorov', 'Сидоров Сидор', DATE '1985-03-03', 2000)
ON CONFLICT (login) DO NOTHING;