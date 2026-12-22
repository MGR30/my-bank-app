# my-bank-app

Микросервисное приложение «Банк» на Spring Boot и Spring Cloud (проектная работа 9-го спринта Яндекс Практикум).

Приложение позволяет пользователю редактировать данные своего аккаунта, пополнять счёт и снимать деньги, переводить средства другому клиенту.

## Архитектура

```text
Браузер
   │  Authorization Code Flow (OIDC)
   ▼
┌──────────────┐  JWT пользователя   ┌──────────────┐
│    front     │────────────────────▶│   gateway    │
│   :8081      │                     │    :8080     │
└──────────────┘                     └──────┬───────┘
                                            │ lb:// (Consul)
                   ┌────────────────────────┼────────────────────────┐
                   ▼                        ▼                        ▼
            ┌─────────────┐          ┌─────────────┐          ┌─────────────┐
            │  accounts   │          │    cash     │          │  transfer   │
            │   :8083     │          │   :8084     │          │   :8085     │
            └──────┬──────┘          └──────┬──────┘          └──────┬──────┘
                   │                        │                        │
                   └──────────────┬─────────┴────────────────────────┘
                                  ▼
                     межсервисные вызовы через gateway
                     с Client Credentials Flow (JWT сервиса)
                                  │
                                  ▼
            ┌──────────────────────────────────────────────────────────────┐
            │                    notifications :8086                        │
            └──────────────────────────────────────────────────────────────┘
```

Инфраструктура:

- **Consul :8500** — Service Discovery и Externalized Config (`config/application/*`).
- **Keycloak :9090** — OAuth 2.0 / OpenID Connect сервер (`realm: bank-realm`).
- **PostgreSQL :5432** — БД `bankdb`, данные `accounts` хранятся в отдельной схеме `accounts`.

### Сервисы

| Сервис        | Порт | Назначение                                                        |
|---------------|------|-------------------------------------------------------------------|
| gateway       | 8080 | Spring Cloud Gateway, маршрутизация `front → микросервисы`         |
| front         | 8081 | Thymeleaf UI + OAuth2 Login (Authorization Code Flow)              |
| accounts      | 8083 | Аккаунты и баланс (Spring Data JPA + PostgreSQL, схема `accounts`) |
| cash          | 8084 | Пополнение и снятие денег                                          |
| transfer      | 8085 | Переводы между счетами (атомарно и идемпотентно через accounts)     |
| notifications | 8086 | Приём и логирование уведомлений                                    |
| postgres      | 5432 | PostgreSQL 16, БД `bankdb`                                         |
| consul        | 8500 | Service Discovery + Externalized Config                            |
| keycloak      | 9090 | OAuth2 Server, realm `bank-realm`                                  |

### Паттерны

- **Gateway API** — `gateway` на Spring Cloud Gateway.
- **Service Discovery** — Consul, регистрация всех сервисов и gateway (`lb://accounts`, `lb://cash`, `lb://transfer`).
- **Externalized/Distributed Config** — Consul KV (`config/application/*`), подключается через `spring.config.import: optional:consul:` во всех модулях.
- **Database per Service** — одна БД PostgreSQL с разграничением схем; данные аккаунтов хранятся в схеме `accounts`.
- **OAuth2 Authorization Code Flow** — фронт получает JWT пользователя с логином `preferred_username` и привилегиями (`accounts`, `cash`, `transfer`).
- **OAuth2 Client Credentials Flow** — микросервисы получают сервисные JWT с правами только на нужные им сервисы.
- **RPI** — синхронные REST-запросы между сервисами через `RestClient`, маршрутизируемые через `gateway` с сервисным JWT; целевые сервисы проверяют scope токена.
- **Circuit Breaker** — Resilience4j на `NotificationClient` и `AccountClient`.
- **Contract Testing** — Spring Cloud Contract для `accounts`, `cash`, `transfer`, `notifications`.

## Технологии

- Java 21
- Spring Boot 3.5.7, Spring Cloud 2025.0.0
- Spring Cloud Gateway, Consul Discovery/Config
- Spring Security OAuth2 (Resource Server + Client), Keycloak 26
- Spring Data JPA + PostgreSQL 16
- Thymeleaf
- Spring Cloud Contract 4.3.4
- Resilience4j
- Docker / Docker Compose
- JUnit 5, Mockito, MockMvc, RestAssuredMockMvc

## Учётные данные

### Пользователи (Keycloak + таблица `accounts.accounts`)

| Логин   | Пароль   | Начальный баланс |
|---------|----------|------------------|
| ivanov  | password | 1000             |
| petrov  | password | 500              |
| sidorov | password | 2000             |

### Клиенты Keycloak

| clientId         | secret           | flow                 | scopes                          |
|------------------|------------------|----------------------|---------------------------------|
| front-client     | front-secret     | authorization_code   | openid, profile, email, accounts, cash, transfer |
| accounts-client  | accounts-secret  | client_credentials   | openid, notifications           |
| cash-client      | cash-secret      | client_credentials   | openid, accounts, notifications |
| transfer-client  | transfer-secret  | client_credentials   | openid, accounts, notifications |

Keycloak Admin Console: `http://localhost:9090`, логин `admin` / `admin`.

## Сборка и тесты

В корне проекта — мультимодульный Maven-проект. Все сервисы собираются одной командой:

```bash
mvn clean package
```

Запуск всех тестов (юнит, WebMvc, Spring Boot Test, Spring Cloud Contract):

```bash
mvn test
```

Executable JAR-файлы после сборки находятся в `*/target/*.jar`.

## Запуск через Docker Compose

Требуется Docker с поддержкой `docker compose`.

```bash
# Полная пересборка и запуск
docker compose build --no-cache
docker compose up -d

# Инициализация общих настроек в Consul KV (один раз после первого старта)
pwsh ./scripts/consul-init.ps1
```

> Для Linux/macOS вместо `pwsh` можно вручную отправить пары из `scripts/consul-init.ps1` в Consul KV через `curl`, либо установить PowerShell.

После старта:

- Приложение: `http://localhost:8081` (логин `ivanov` / `password`)
- Keycloak: `http://localhost:9090`
- Consul UI: `http://localhost:8500/ui/dc1/services`

Данные PostgreSQL сохраняются в Docker volume `postgres-data`. Скрипт `init-db/01-schemas.sql` выполняется только при создании нового volume; после добавления таблицы `accounts.transfers` пересоздайте volume (`docker compose down -v`). Realm Keycloak импортируется из `keycloak/realm-export.json` при запуске контейнера Keycloak; если менялся файл realm, пересоздайте контейнер:

```bash
docker compose rm -sf keycloak
docker compose up -d keycloak
```

Для полной очистки, включая данные БД и Keycloak:

```bash
docker compose down -v
```

## Локальный запуск из IDE

1. Поднимите инфраструктуру:

   ```bash
   docker compose up -d postgres consul keycloak
   pwsh ./scripts/consul-init.ps1
   ```

2. Соберите проект: `mvn clean package -DskipTests`.

3. Запустите приложения (в IDE или из терминала). Порядок: `accounts`, `notifications`, `cash`, `transfer`, `gateway`, `front`. Например:

   ```bash
   java -jar accounts/target/accounts-1.0.0-SNAPSHOT.jar
   java -jar notifications/target/notifications-1.0.0-SNAPSHOT.jar
   java -jar cash/target/cash-1.0.0-SNAPSHOT.jar
   java -jar transfer/target/transfer-1.0.0-SNAPSHOT.jar
   java -jar gateway/target/gateway-1.0.0-SNAPSHOT.jar
   java -jar front/target/front-1.0.0-SNAPSHOT.jar
   ```

По умолчанию локальные сервисы используют `localhost`: PostgreSQL `5432`, Consul `8500`, Keycloak `9090`, gateway `8080`. При необходимости адреса переопределяются переменными окружения:

| Переменная                    | Назначение                                  |
|-------------------------------|---------------------------------------------|
| `SPRING_CLOUD_CONSUL_HOST`    | Хост Consul (по умолчанию `localhost`)      |
| `SPRING_CLOUD_CONSUL_PORT`    | Порт Consul (по умолчанию `8500`)           |
| `SPRING_DATASOURCE_URL`       | JDBC URL PostgreSQL                         |
| `KEYCLOAK_JWK_SET_URI`        | JWK Set URI Keycloak                        |
| `KEYCLOAK_TOKEN_URI`          | Token endpoint Keycloak                     |
| `KEYCLOAK_AUTHORIZATION_URI`  | Authorization endpoint для браузера (front) |
| `GATEWAY_URL`                 | URL gateway для front (по умолчанию `http://localhost:8080`) |
| `SERVICES_GATEWAY_URL`        | URL gateway для межсервисных вызовов accounts/cash/transfer (по умолчанию `http://localhost:8080`) |

## Примечания по безопасности и функциональности

- Пользовательский JWT содержит логин (`preferred_username`) и scopes `accounts`, `cash`, `transfer`; сервисные JWT выдаются по Client Credentials Flow с минимально нужными scopes.
- `GET /api/accounts/{login}/sum` для пользовательского токена доступен только по своему логину; изменение суммы (`POST /api/accounts/{login}/sum`) разрешено только внутренним сервисным токенам.
- Валидация данных аккаунта (обязательное имя и возраст 18+) выполняется как на фронте, так и в `accounts`; валидация суммы cash/transfer — в соответствующих сервисах.
- Выход из приложения доступен по `/logout` (OIDC logout через Keycloak).
- Формы фронта защищены CSRF-токеном; POST без токена отклоняется до вызова gateway.
- Изменение баланса и перевод выполняются атомарными операциями в БД. Перевод принимает `requestId` и идемпотентно повторяется при потере ответа; повтор с тем же `requestId` не двигает деньги второй раз.
- Интеграционный тест `AccountServicePostgresIntegrationTest` проверяет конкурентные списания и идемпотентность перевода на PostgreSQL через Testcontainers (требуется запущенный Docker; без Docker тест пропускается).
