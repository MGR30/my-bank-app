markdown
# my-bank-app

Микросервисное приложение «Банк» (проектная работа 9-го спринта Яндекс Практикум).

## Архитектура
Браузер
│ Authorization Code Flow
▼
┌─────────┐ JWT (user) ┌─────────┐
│ front │───────────────▶│ gateway │
│ :8081 │ │ :8080 │
└─────────┘ └────┬────┘
│ lb://
┌───────────────────────┼────────────────────────┐
▼ ▼ ▼
┌───────────┐ ┌───────────┐ ┌───────────┐
│ accounts │◀─────────│ cash │ │ transfer │
│ :8083 │ │ :8084 │───────────▶│ :8085 │
└─────┬─────┘ └─────┬─────┘ └─────┬─────┘
│ │ │
│ Client Credentials Flow (JWT service) │
▼ ▼ ▼
┌──────────────────────────────────────────────────────────┐
│ notifications :8086 │
└──────────────────────────────────────────────────────────┘

Service Discovery / Config: Consul :8500
OAuth2 Server: Keycloak :9090
DB: PostgreSQL :5432 (schema-per-service)

text

### Сервисы

| Сервис        | Порт | Назначение                                                       |
|---------------|------|------------------------------------------------------------------|
| gateway       | 8080 | Spring Cloud Gateway, маршрутизация `front → микросервисы`       |
| front         | 8081 | Thymeleaf UI + OAuth2 Login (Authorization Code Flow)            |
| accounts      | 8083 | Аккаунты, баланс (JPA + PostgreSQL, schema `accounts`)           |
| cash          | 8084 | Пополнение / снятие                                              |
| transfer      | 8085 | Переводы между счетами                                           |
| notifications | 8086 | Логирование уведомлений                                          |
| postgres      | 5432 | БД `bankdb` (пользователь `bankuser` / `bankpass`)               |
| consul        | 8500 | Service Discovery + Externalized Config                          |
| keycloak      | 9090 | OAuth2 Server, realm `bank-realm`                                |

### Паттерны

- **Gateway API** — `gateway` (Spring Cloud Gateway)
- **Service Discovery** — Consul
- **Externalized/Distributed Config** — Consul KV (`config/application/*`)
- **Database per Service** — одна БД, разные схемы (`accounts`, `cash`, `transfer`, `notifications`)
- **OAuth2 Authorization Code Flow** — фронт получает JWT пользователя
- **OAuth2 Client Credentials Flow** — микросервисы получают сервисные JWT
- **Circuit Breaker** — Resilience4j на `NotificationClient` и `AccountClient`
- **Contract Testing** — Spring Cloud Contract (модули `accounts`, `cash`)

## Технологии

- Java 21
- Spring Boot 3.5.7, Spring Cloud 2025.0.0
- Spring Cloud Gateway, Consul Discovery/Config
- Spring Security OAuth2 (Resource Server + Client)
- Spring Data JPA + PostgreSQL 16
- Thymeleaf
- Spring Cloud Contract 4.3.3
- Resilience4j (через `spring-cloud-starter-circuitbreaker-resilience4j`)
- Docker / Docker Compose
- JUnit 5, Mockito, MockMvc, RestAssuredMockMvc

## Учётные данные

### Пользователи (Keycloak + `accounts.accounts`)

| Логин   | Пароль   | Начальный баланс |
|---------|----------|------------------|
| ivanov  | password | 1000             |
| petrov  | password | 500              |
| sidorov | password | 2000             |

### Клиенты Keycloak

| clientId         | secret           | flow                   |
|------------------|------------------|------------------------|
| front-client     | front-secret     | authorization_code     |
| accounts-client  | accounts-secret  | client_credentials     |
| cash-client      | cash-secret      | client_credentials     |
| transfer-client  | transfer-secret  | client_credentials     |

### Keycloak Admin Console

- URL: `http://localhost:9090`
- admin / admin

## Запуск через Docker Compose

```bash
# Полная пересборка и запуск
docker compose down -v
docker compose build --no-cache
docker compose up -d

# Инициализация общих настроек в Consul KV (один раз после старта)
pwsh ./scripts/consul-init.ps1
После старта:

Фронт: http://localhost:8081 (логин ivanov / password)

Consul UI: http://localhost:8500/ui/dc1/services

Keycloak: http://localhost:9090