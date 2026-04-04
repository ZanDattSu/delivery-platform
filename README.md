# Delivery Platform

## О проекте

Стек: `Spring Boot + Hibernate`, `Spring Data JPA`, `Spring Cloud Gateway`, `Docker`, `PostgreSQL`, `Kafka`, `Redis`, `OpenTelemetry(Grafana, Mimir, Loki, Tempo)`

Проект: Система доставки еды на микросервисах с разделением синхронного и асинхронного взаимодействия, устойчивостью к сбоям и наблюдаемостью.

В проекте 3 бизнес-сервиса:

- `order-service` — заказы
- `payment-service` — оплата
- `delivery-service` — доставка

Сервисы организованы как модульный backend с общими контрактами в `platform-libs`.

Снаружи используется `api-gateway` как единая входная точка.


## Архитектура


Архитектурные принципы:

- Доступ снаружи через `API Gateway`
- Синхронное взаимодействие: `HTTP`
- Асинхронное взаимодействие: `Kafka`
- Модель данных: `database-per-service` (у каждого сервиса своя БД)
- `Redis`: rate limiting и кеширование
-  Отказоустойчивость: `Circuit Breaker`, `Rate limiter` 
- `Observability`: логи, метрики, трейсы, профилирование, healthchecks

## Ключевые возможности

- API Gateway (`Spring Cloud Gateway`)
  - роутинг `/api/orders/**`, `/api/payments/**`, `/api/deliveries/**`
  - Circuit Breaker c fallback-эндпоинтами
  - глобальный fixed-window rate limit (по `X-API-KEY` или IP)
- Order Service
  - создание/обновление/удаление заказа
  - оплата заказа и назначение доставки через `payment-service` и `delivery-serivce`
  - история заказов конкретного пользователя с пагинацией
  - отмена заказа
  - Redis cache + метрики доменных событий
- Payment Service
  - приём и сохранение платежей
- Delivery Service
  - обработка `OrderPaidEvent`
  - назначение курьера и публикация `DeliveryAssignedEvent`
- Инфраструктура
  - отдельная PostgreSQL БД для каждого сервиса + Liquibase миграции
  - Kafka
  - OpenTelemetry + Grafana LGTM:
    - Loki (логи)
    - Grafana (визуализация)
    - Tempo (трейсы)
    - Mimir (метрики)

## Технологии

- Java 21
- Spring Boot 4
- Spring Cloud Gateway + Resilience4j
- Spring Data JPA, Redis, Kafka
- Liquibase
- OpenTelemetry (metrics/traces/logs)
- Gradle (multi-module)

## Структура проекта

- `api-gateway` — входная точка и защита трафика
- `order-service` — доменная логика заказов
- `payment-service` — обработка платежей
- `delivery-service` — назначение доставки по событиям
- `platform-libs` — общие DTO и Kafka events

## Быстрый старт

### 1) Поднять инфраструктуру

```bash
docker compose up -d
```

### 2) Запустить сервисы (4 терминала)

```bash
./gradlew :api-gateway:bootRun
./gradlew :order-service:bootRun
./gradlew :payment-service:bootRun
./gradlew :delivery-service:bootRun
```

На Windows:

```bash
.\gradlew.bat :api-gateway:bootRun
.\gradlew.bat :order-service:bootRun
.\gradlew.bat :payment-service:bootRun
.\gradlew.bat :delivery-service:bootRun
```

## Demo API (через gateway :8080)

### Создать заказ

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId":"11111111-1111-1111-1111-111111111111",
    "items":[{"productId":"22222222-2222-2222-2222-222222222222","quantity":2,"price":1200}]
  }'
```

### Оплатить заказ

```bash
curl -X PATCH http://localhost:8080/api/orders/{orderId}/pay \
  -H "Content-Type: application/json" \
  -d '{"paymentMethod":"CARD"}'
```

После успешной оплаты запускается асинхронная цепочка:
`order-service -> OrderPaidEvent -> delivery-service -> DeliveryAssignedEvent -> order-service`.

## Наблюдаемость и документация

- Actuator health:
  - `http://localhost:8080/actuator/health`
  - `http://localhost:8081/actuator/health`
  - `http://localhost:8082/actuator/health`
  - `http://localhost:8083/actuator/health`
- Swagger UI:
  - `http://localhost:8081/swagger-ui/index.html`
  - `http://localhost:8082/swagger-ui/index.html`
  - `http://localhost:8083/swagger-ui/index.html`
- Grafana LGTM:
  - `http://localhost:3000`
