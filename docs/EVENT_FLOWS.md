# Межсервисные события и потоки данных

> Снимок контрактов по исходному коду на 31 декабря 2026 года. Перед изменением payload сверять producer и consumer в коде.

## 1. Redis Streams

| Stream | Основные producer / consumer | Назначение |
|---|---|---|
| `cor.events.dj.incoming.v1` | Rotation → `cor-dj` | Запросы стратегий и события запуска стратегии |
| `cor.events.rotation.incoming.v1` | `cor-dj` → Rotation | Результаты генерации playback strategy |
| `cor.events.notification.incoming.v1` | Rotation / `cor-dj` → Notification | Входящие события notification routing |
| `cor.events.notification.scrobble.v1` | Notification internal consumer | Scrobbling jobs |
| `cor.events.notification.errors.v1` | Notification internal consumer | Ошибки и error notifications |
| `cor.events.notification.nostr.v1` | Notification internal consumer | Nostr publication events |

Consumer groups:
- Rotation: `cor-rotation`, consumer `rotation-1`.
- DJ: `cor-dj`, consumer `cor-dj`.
- Notification: `notification-service`, consumer `notification-1`.

## 2. Event envelope

Общая форма события включает:
- `eventId` — идентификатор события.
- `type` — тип события.
- `payload` — полезная нагрузка.
- `createdAt` — время создания.
- `expiresAt` — время истечения; `-1` используется для событий без срока истечения.

Формат отдельных payload зависит от типа события. Не считать все события одним DTO только из-за общего envelope.

## 3. AI DJ strategy flow

```mermaid
sequenceDiagram
    participant Rotation
    participant Stream as cor.events.dj.incoming.v1
    participant DJ as cor-dj
    participant DB as PostgreSQL / dj schema
    participant LLM as LLM API
    participant Out as cor.events.rotation.incoming.v1

    Rotation->>Stream: DJ_STRATEGY_REQUESTED
    Stream-->>DJ: consumer group cor-dj
    DJ->>DB: persist request / read statistics
    DJ->>LLM: generate strategy JSON
    LLM-->>DJ: generated strategy
    DJ->>DB: save strategy and history
    DJ->>Out: DJ_STRATEGY_GENERATED
    Out-->>Rotation: consume strategy result
```

При старте выбранной стратегии Rotation публикует `DJ_STRATEGY_STARTED` с `strategyId`, `startedAt` и snapshot текущего трека. DJ использует это событие как контекст для генерации поста.

## 4. DJ post → Notification → Nostr

```mermaid
sequenceDiagram
    participant Rotation
    participant DJStream as cor.events.dj.incoming.v1
    participant DJ as cor-dj
    participant NotifyStream as cor.events.notification.incoming.v1
    participant Notification
    participant NostrStream as cor.events.notification.nostr.v1
    participant Relays as Nostr relays

    Rotation->>DJStream: DJ_STRATEGY_STARTED
    DJStream-->>DJ: strategy started event
    DJ->>DJ: generate DJ post
    DJ->>NotifyStream: DJ_POST_GENERATED
    NotifyStream-->>Notification: route incoming event
    Notification->>NostrStream: enqueue Nostr publication
    NostrStream-->>Notification: Nostr consumer
    Notification->>Relays: publish event
```

Текущие особенности Nostr publishing:
- Notification публикует text note, kind `1`.
- Добавляется tag `t=coldorbitradio`.
- DJ может передавать track tag `track` со значением `Artist - Title`.
- Private key поступает через mounted secret; relay addresses — из JSON config.
- Backend relay config валидирует `wss://` URLs.
- Собственный private relay не входит в текущий Compose.

**Ограничение:** publisher в Notification сейчас задаёт kind `1` при создании outbound event. Не предполагать, что произвольный kind из DJ payload уже поддержан.

## 5. Scrobbling и playback events

Liquidsoap отправляет Rotation webhook events: `track_start`, `track_end`, `track_scrobble`, `queue_empty`.

Rotation обновляет playback state, историю и статистику трека, а notification-related события публикует в Redis. Notification маршрутизирует now-playing/scrobble в scrobble stream, ошибки — в errors stream, `DJ_POST_GENERATED` — в Nostr stream.

Notification поддерживает Last.fm и Libre.fm now-playing/scrobbling. Retry-policy остаётся открытой задачей [#76](https://github.com/NST069/cold-orbit-radio_core/issues/76).

## 6. Reliability patterns

В коде используются Redis consumer groups, ACK, pending recovery / claim, Outbox tables, Inbox / Outbox idempotency и retry для временных ошибок в отдельных pipeline.

Связанные Issues: [#76 retry](https://github.com/NST069/cold-orbit-radio_core/issues/76), [#35 metrics](https://github.com/NST069/cold-orbit-radio_core/issues/35), [#37 track DLQ](https://github.com/NST069/cold-orbit-radio_core/issues/37), [#87 Analyzer outbox refactor](https://github.com/NST069/cold-orbit-radio_core/issues/87).

## 7. Правила изменения event contracts

1. Найти producer и все consumers.
2. Проверить stream name, consumer group, `type`, payload schema и envelope.
3. Проверить outbox persistence, retries, pending recovery и ACK semantics.
4. Проверить backward compatibility при rolling deployment.
5. Обновить тесты producer/consumer и этот документ.
6. Если событие влияет на frontend, проверить API/UI отдельно: frontend Nostr Feed читает relays напрямую, а не Redis.
