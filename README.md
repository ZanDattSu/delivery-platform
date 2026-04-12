# Delivery Platform

Микросервисная платформа доставки.

Стек: `Java 21`, `Spring Boot 4`, `Spring Cloud Gateway`, `PostgreSQL`, `Kafka`, `Redis`, `Liquibase`, `OpenTelemetry + Grafana LGTM`, `Gradle (multi-module)`.

![Architecture](arch.jpg)

## Состав репозитория

- `api-gateway` - единая входная точка, маршрутизация, circuit breaker, rate limiting.
- `order-service` - заказы: создание, чтение, обновление, удаление, оплата, отмена, история.
- `payment-service` - прием и сохранение платежей.
- `delivery-service` - обработка событий оплаты и назначение доставки.
- `platform-libs` - общие DTO и Kafka-события.

## Архитектура взаимодействия

1. Клиент работает через `api-gateway` (`:8080`).
2. Заказ создается в `order-service` (`:8081`).
3. Оплата запускается через `PATCH /api/orders/{id}/pay`.
4. `order-service` синхронно вызывает `payment-service`.
5. При успешной оплате публикуется `OrderPaidEvent` в `orders.events`.
6. `delivery-service` потребляет событие, назначает курьера, публикует `DeliveryAssignedEvent` в `delivery.events`.
7. `order-service` потребляет `DeliveryAssignedEvent` и переводит заказ в `DELIVERY_ASSIGNED`.

## Инфраструктура и healthcheck

Инфраструктура поднимается через `docker compose up -d`.

Компоненты:

- PostgreSQL: `5432` (`order_db`), `5433` (`payment_db`), `5434` (`delivery_db`)
- Kafka: `9092`
- Redis: `6379`
- Grafana LGTM: `3000` (+ OTLP `4317/4318`)

Для всех сервисов доступны healthcheck-эндпоинты:

- Gateway health: <http://localhost:8080/actuator/health>
- Order health: <http://localhost:8081/actuator/health>
- Payment health: <http://localhost:8082/actuator/health>
- Delivery health: <http://localhost:8083/actuator/health>

## База данных

Каждый сервис владеет своей БД (database-per-service):

![](db_scheme.png)

- `order_db` (`order-service`): таблицы `orders`, `order_item`;
- `payment_db` (`payment-service`): таблица `payments`;
- `delivery_db` (`delivery-service`): таблица `deliveries`.

Важно: `payments` и `deliveries` не связаны внешними ключами с `orders`, потому что это таблицы других сервисов и других БД.  
Связность между сервисами реализована через `HTTP + Kafka events`, а не через межсервисные SQL-связи.

## API

Внешняя точка входа: `http://localhost:8080`.

### Gateway routes

- `/api/orders/** -> http://localhost:8081`
- `/api/payments/** -> http://localhost:8082`
- `/api/deliveries/** -> http://localhost:8083`

### Gateway resilience

- Circuit breaker + fallback:
  - `/fallback/orders`
  - `/fallback/payments`
  - `/fallback/delivery`
- Global rate limit (fixed window, Redis):
  - ключ клиента: `X-API-KEY`, если нет - IP
  - по умолчанию: `10` запросов за `60s`

### Что умеют эндпоинты

`POST /api/orders`  
Создает заказ и фиксирует его в статусе `PENDING_PAYMENT`.

`GET /api/orders/{id}`  
Возвращает карточку заказа с кешированием в Redis (быстрые повторные чтения).

`GET /api/orders/item/{id}`  
Возвращает отдельную позицию заказа.

`PATCH /api/orders/{id}/pay`  
Запускает оплату, вызывает `payment-service`, публикует событие в Kafka и стартует цепочку назначения доставки.

`PATCH /api/orders/{id}/cancel`  
Отменяет заказ с валидацией допустимых бизнес-статусов.

`GET /api/orders/history?customerId=...&page=...`  
Возвращает историю заказов клиента с пагинацией и сводкой по позициям.

`PUT /api/orders/{id}`  
Обновляет заказ.

`DELETE /api/orders/{id}`  
Удаляет заказ.

`POST /api/payments`  
Создает платеж (идемпотентно по `orderId`), возвращает финальный `paymentStatus`.

`/api/deliveries/**`  
Маршрут заведен в gateway; публичных REST-ручек в `delivery-service` нет, доставка назначается событиями Kafka.

Практический нюанс: `paymentMethod=SPLIT` в текущей логике приводит к `PAYMENT_FAILED`, `CARD` и `QR` - к `PAYMENT_SUCCEEDED`.

## Kafka

- Топик оплаты: `orders.events` (`OrderPaidEvent`)
- Топик доставки: `delivery.events` (`DeliveryAssignedEvent`)
- Bootstrap server: `localhost:9092`

## Redis

`order-service` кеширует `orders` (TTL `1 minute`) для чтения заказа по id.

## Swagger

Swagger-документация доступна по пути: `http://localhost:{порт сервиса}/swagger-ui/index.html`.

## Observability

В проект добавлена наблюдаемость:

- централизованные логи, метрики и трейсы по всем сервисам;
- сквозная трассировка запроса: gateway -> order -> payment -> kafka -> delivery;
- технические метрики HTTP/репозиториев и кастомные доменные метрики в `order-service`;
- healthcheck у каждого сервиса для быстрого контроля готовности;
- единая точка визуализации: Grafana LGTM `http://localhost:3000`;
- экспорт телеметрии по OTLP: `4317` (gRPC), `4318` (HTTP).

#### Примеры трассировки:
![](trace.png)
![](trace-pay.png)


Кастомные метрики (`OrderMetrics`):

- счетчики бизнес-потока: `orders_created_total`, `orders_paid_total`, `orders_cancelled_total`, `orders_payment_failed_total`, `orders_delivery_assigned_total`;
- надежность внешних и асинхронных интеграций: `external_call_errors_total`, `kafka_messages_processed_total`, `kafka_processing_errors_total`;
- переходы состояний заказа: `order_state_transitions_total` с тегами `from`/`to`;
- тайминги критичных этапов: `payment_processing_duration_seconds`, `external_call_duration_seconds`, `order_time_to_state_duration_seconds`, `delivery_assignment_duration_seconds`;
- распределение выручки/чека: `orders_amount` (base unit: `rub`);
- кэш: `cache_hits_total`, `cache_misses_total`, `cache_errors_total`, `cache_reads_total`, `cache_writes_total`, `cache_read_duration_seconds`, `cache_write_duration_seconds`, `cache_in_flight_operations`;
- база данных: `db_reads_total`, `db_writes_total`, `db_errors_total`, `db_operation_duration_seconds`, `db_in_flight_operations`.

SLO/нагрузочные метрики:

- RPS, error rate и latency по HTTP: `http.server.requests`;
- p50/p95/p99 latency уже включены (конфиг `management.metrics.distribution.percentiles` для `http.server.requests`);
